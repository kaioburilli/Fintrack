import 'dart:async';
import 'dart:convert';

import 'package:fintrack/main.dart';
import 'package:fintrack/features/expenses/expenses_api.dart';
import 'package:fintrack/features/financial/monthly_financial_summary_section.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

import 'financial_api_test.dart' show result;
import 'widget_test.dart' show jsonResponse;
import 'income_widget_test.dart' show fill, expense;
import 'period_widget_test.dart' show dates, press;
import 'summary_widget_test.dart' show editSummary, tapAction;

void main() {
  testWidgets(
    'both tabs preserve their filters while one global month remains selected',
    (tester) async {
      final requests = <http.Request>[];
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 12, 20),
          api: ExpensesApi(
            baseUrl: 'http://localhost:8080',
            client: MockClient((request) async {
              requests.add(request);
              if (request.url.path.endsWith('financial-summary')) {
                return jsonResponse(
                  jsonEncode({
                    ...result(),
                    'year': int.parse(request.url.queryParameters['year']!),
                    'month': int.parse(request.url.queryParameters['month']!),
                  }),
                  200,
                );
              }
              return jsonResponse('{"items":[]}', 200);
            }),
          ),
        ),
      );
      await tester.pumpAndSettle();
      await dates(tester);
      await press(tester, 'Filtrar');
      await tapAction(tester, find.text('Receitas'));
      await dates(tester, '01/12/2026', '19/12/2026');
      await press(tester, 'Filtrar');
      await editSummary(tester, 'Novembro', '2026');
      await tapAction(tester, find.text('Consultar resumo'));
      expect(find.byKey(const ValueKey('summaryMonth')), findsOneWidget);
      expect(find.text('Novembro de 2026'), findsOneWidget);
      expect(find.text('Resultado positivo: R\$ 64,10'), findsOneWidget);
      // Draft controls belong to the page and survive section rebuilds.
      await editSummary(tester, 'Outubro', '2025');
      await tapAction(tester, find.text('Despesas'));
      expect(
        find.text('Período aplicado: 01/11/2026 a 30/11/2026'),
        findsOneWidget,
      );
      await tapAction(tester, find.text('Receitas'));
      expect(
        find.text('Período aplicado: 01/12/2026 a 19/12/2026'),
        findsOneWidget,
      );
      expect(requests.where((r) => r.url.path.endsWith('/incomes')).length, 2);
      expect(requests.where((r) => r.url.path.endsWith('/expenses')).length, 2);
      expect(find.byType(MonthlyFinancialSummarySection), findsOneWidget);
      expect(find.text('Novembro de 2026'), findsOneWidget);
      expect(
        tester
            .widget<TextFormField>(find.byKey(const ValueKey('summaryYear')))
            .controller!
            .text,
        '2025',
      );
      expect(
        tester
            .widget<DropdownButtonFormField<int>>(
              find.byKey(const ValueKey('summaryMonth')),
            )
            .initialValue,
        10,
      );
      await tapAction(tester, find.byTooltip('Atualizar resumo'));
      expect(
        requests
            .lastWhere((r) => r.url.path.endsWith('financial-summary'))
            .url
            .queryParameters,
        {'year': '2026', 'month': '11'},
      );
    },
  );

  for (final listFails in [false, true]) {
    testWidgets(
      'confirmed income keeps success and periods when summary fails; listFails=$listFails',
      (tester) async {
        var posts = 0;
        final lists = <Map<String, String>>[];
        final summaries = <Map<String, String>>[];
        var expenses = 0;
        await tester.pumpWidget(
          FinTrackApp(
            now: () => DateTime(2026, 12, 20),
            api: ExpensesApi(
              baseUrl: 'http://localhost',
              client: MockClient((request) async {
                if (request.url.path.endsWith('financial-summary')) {
                  summaries.add(request.url.queryParameters);
                  if (posts > 0) return jsonResponse('{}', 503);
                  return jsonResponse(
                    jsonEncode(
                      result(
                        income: '50.00',
                        expense: '100.00',
                        balance: '-50.00',
                      ),
                    ),
                    200,
                  );
                }
                if (request.url.path.endsWith('expenses')) {
                  expenses++;
                  return jsonResponse('{"items":[]}', 200);
                }
                if (request.method == 'POST') {
                  posts++;
                  return jsonResponse(jsonEncode(expense()), 201);
                }
                lists.add(request.url.queryParameters);
                return jsonResponse(
                  posts > 0 && listFails ? '{}' : '{"items":[]}',
                  posts > 0 && listFails ? 503 : 200,
                );
              }),
            ),
          ),
        );
        await tester.pumpAndSettle();
        expect(find.text('Resultado negativo: R\$ -50,00'), findsOneWidget);
        await tapAction(tester, find.text('Receitas'));
        await dates(tester);
        await press(tester, 'Filtrar');
        await fill(tester);
        await tester.tap(find.text('Salvar receita'));
        await tester.pumpAndSettle();
        expect(find.text('Receita cadastrada com sucesso.'), findsOneWidget);
        expect(
          find.text('Período aplicado: 01/11/2026 a 30/11/2026'),
          findsOneWidget,
        );
        expect(lists.last, {
          'startDate': '2026-11-01',
          'endDate': '2026-11-30',
        });
        expect(summaries.last, {'year': '2026', 'month': '12'});
        expect(summaries.length, 2);
        expect(expenses, 1);
        expect(posts, 1);
        expect(find.byKey(const ValueKey('financialResult')), findsNothing);
        expect(find.byKey(const ValueKey('retrySummary')), findsOneWidget);
        expect(
          find.byKey(const ValueKey('retryIncomes')),
          listFails ? findsOneWidget : findsNothing,
        );
      },
    );
  }

  testWidgets(
    'pending income list cannot alter a newer summary or the expense filter',
    (tester) async {
      final old = Completer<http.Response>();
      var incomeCalls = 0;
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 12, 20),
          api: ExpensesApi(
            baseUrl: 'http://localhost',
            client: MockClient((request) async {
              if (request.url.path.endsWith('financial-summary')) {
                return jsonResponse(
                  jsonEncode(
                    result(
                      income: '90071992547409.93',
                      expense: '0.00',
                      balance: '90071992547409.93',
                    ),
                  ),
                  200,
                );
              }
              if (request.url.path.endsWith('incomes') && ++incomeCalls == 1) {
                return old.future;
              }
              return jsonResponse('{"items":[]}', 200);
            }),
          ),
        ),
      );
      await tester.pumpAndSettle();
      await tapAction(tester, find.text('Receitas'), settle: false);
      await tapAction(tester, find.text('Despesas'), settle: false);
      await dates(tester);
      // The pending income request deliberately keeps an offstage spinner alive.
      await tester.ensureVisible(find.text('Filtrar'));
      await tester.tap(find.text('Filtrar'));
      await tester.pump();
      old.complete(jsonResponse('{"items":[]}', 200));
      await tester.pumpAndSettle();
      expect(
        find.text('Período aplicado: 01/11/2026 a 30/11/2026'),
        findsOneWidget,
      );
      expect(
        find.text('Resultado positivo: R\$ 90071992547409,93'),
        findsOneWidget,
      );
      expect(tester.takeException(), isNull);
    },
  );
}
