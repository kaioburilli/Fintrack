import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:fintrack/features/incomes/income_panel.dart';
import 'package:fintrack/features/incomes/incomes_api.dart';

Map<String, dynamic> expense() => {
  'id': '00000000-0000-4000-8000-000000000001',
  'description': 'Almoço',
  'category': 'SALARIO',
  'amount': '35.90',
  'currency': 'BRL',
  'receivedDate': '2026-12-19',
};
IncomesApi api(
  Future<http.Response> Function(http.Request) handler, {
  Future<http.Response> Function(http.Request)? summary,
}) => IncomesApi(
  client: MockClient((request) async {
    if (request.url.path == '/api/v1/financial-summary') {
      return summary == null
          ? summaryResponse(request, '0.00')
          : await summary(request);
    }
    return handler(request);
  }),
  baseUrl: 'http://localhost:8080',
);

http.Response summaryResponse(http.Request request, String total) =>
    jsonResponse(
      jsonEncode({
        'year': int.parse(request.url.queryParameters['year']!),
        'month': int.parse(request.url.queryParameters['month']!),
        'incomeTotal': '0.00',
        'expenseTotal': total,
        'balance': total == '0.00' ? '0.00' : '-$total',
        'currency': 'BRL',
      }),
      200,
    );

Future<void> fill(WidgetTester tester) async {
  await tester.ensureVisible(find.text('Nova receita'));
  await tester.pump();
  await tester.tap(find.text('Nova receita'));
  await tester.pumpAndSettle();
  await tester.enterText(find.byType(TextFormField).at(0), '  Almoço  ');
  await tester.tap(find.byType(DropdownButtonFormField<String>));
  await tester.pumpAndSettle();
  await tester.tap(find.text('Salário').last);
  await tester.pumpAndSettle();
  await tester.enterText(find.byType(TextFormField).at(1), '35,90');
  await tester.enterText(find.byType(TextFormField).at(2), '19/12/2026');
  await tester.ensureVisible(find.text('Salvar receita'));
  await tester.pump();
}

void main() {
  testWidgets('income list loading stays distinct from empty', (tester) async {
    final pending = Completer<http.Response>();
    await tester.pumpWidget(IncomeTestApp(api: api((_) => pending.future)));
    await tester.pump();
    expect(find.text('Carregando receitas…'), findsOneWidget);
    expect(find.text('Nenhuma receita cadastrada'), findsNothing);
    pending.complete(jsonResponse('{"items":[]}', 200));
    await tester.pumpAndSettle();
    expect(find.text('Carregando receitas…'), findsNothing);
    expect(find.text('Nenhuma receita cadastrada'), findsOneWidget);
  });

  testWidgets('failed recovery keeps the form and never sends another POST', (
    tester,
  ) async {
    var gets = 0;
    var posts = 0;
    await tester.pumpWidget(
      IncomeTestApp(
        api: api((request) async {
          if (request.method == 'GET') {
            gets++;
            return gets == 1
                ? jsonResponse('{"items":[]}', 200)
                : jsonResponse('{}', 503);
          }
          posts++;
          throw http.ClientException('Connection lost');
        }),
      ),
    );
    await tester.pumpAndSettle();
    await fill(tester);
    await tester.tap(find.text('Salvar receita'));
    await tester.pumpAndSettle();
    await tester.ensureVisible(
      find.text('Consultar histórico antes de reenviar'),
    );
    await tester.pump();
    await tester.tap(find.text('Consultar histórico antes de reenviar'));
    await tester.pumpAndSettle();
    expect(find.text('  Almoço  '), findsOneWidget);
    expect(find.textContaining('Os campos foram preservados'), findsOneWidget);
    expect(posts, 1);
    expect(gets, 2);
  });

  testWidgets('late list response cannot overwrite a newer refresh', (
    tester,
  ) async {
    final oldResponse = Completer<http.Response>();
    var gets = 0;
    await tester.pumpWidget(
      IncomeTestApp(
        api: api((request) async {
          if (request.method == 'POST') {
            return jsonResponse(jsonEncode(expense()), 201);
          }
          if (++gets == 1) return oldResponse.future;
          return jsonResponse(
            jsonEncode({
              'items': [expense()],
            }),
            200,
          );
        }),
      ),
    );
    // Initial GET is still pending; use a successful creation to trigger a newer GET.
    await fill(tester);
    await tester.tap(find.text('Salvar receita'));
    await tester.pumpAndSettle();
    expect(find.text('Almoço'), findsOneWidget);
    oldResponse.complete(jsonResponse('{"items":[]}', 200));
    await tester.pumpAndSettle();
    expect(find.text('Almoço'), findsOneWidget);
    expect(find.text('Nenhuma receita cadastrada'), findsNothing);
  });

  testWidgets('loading then empty list', (tester) async {
    final pending = Completer<http.Response>();
    await tester.pumpWidget(IncomeTestApp(api: api((_) => pending.future)));
    await tester.pump();
    expect(find.byType(CircularProgressIndicator), findsOneWidget);
    expect(find.text('Nova receita'), findsOneWidget);
    pending.complete(jsonResponse('{"items":[]}', 200));
    await tester.pumpAndSettle();
    expect(find.text('Nenhuma receita cadastrada'), findsOneWidget);
  });
  testWidgets('list failure and explicit retry', (tester) async {
    var calls = 0;
    await tester.pumpWidget(
      IncomeTestApp(
        api: api(
          (_) async => ++calls == 1
              ? jsonResponse('{}', 503)
              : jsonResponse(
                  jsonEncode({
                    'items': [expense()],
                  }),
                  200,
                ),
        ),
      ),
    );
    await tester.pumpAndSettle();
    expect(find.text('Nenhuma receita cadastrada'), findsNothing);
    final retry = find.byKey(const ValueKey('retryIncomes'));
    await tester.ensureVisible(retry);
    await tester.pump();
    await tester.tap(retry);
    await tester.pumpAndSettle();
    expect(find.text('Almoço'), findsOneWidget);
    expect(find.text('R\$ 35,90'), findsOneWidget);
  });
  testWidgets('validates before POST', (tester) async {
    var posts = 0;
    await tester.pumpWidget(
      IncomeTestApp(
        api: api((request) async {
          if (request.method == 'POST') posts++;
          return jsonResponse('{"items":[]}', 200);
        }),
      ),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.text('Nova receita'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Salvar receita'));
    await tester.pumpAndSettle();
    expect(posts, 0);
    expect(find.text('Informe a descrição.'), findsOneWidget);
    expect(find.text('Selecione uma categoria.'), findsOneWidget);
  });
  testWidgets('one POST while pending and confirmed success', (tester) async {
    final pending = Completer<http.Response>();
    var posts = 0;
    var gets = 0;
    await tester.pumpWidget(
      IncomeTestApp(
        api: api((request) async {
          if (request.method == 'GET') {
            gets++;
            return jsonResponse(
              jsonEncode({
                'items': posts == 0 ? [] : [expense()],
              }),
              200,
            );
          }
          posts++;
          expect(jsonDecode(request.body), {
            'description': 'Almoço',
            'category': 'SALARIO',
            'amount': '35.90',
            'receivedDate': '2026-12-19',
          });
          return pending.future;
        }),
      ),
    );
    await tester.pumpAndSettle();
    await fill(tester);
    await tester.tap(find.text('Salvar receita'));
    await tester.pump();
    expect(find.text('Receita cadastrada com sucesso.'), findsNothing);
    expect(
      tester.widget<FilledButton>(find.byType(FilledButton).last).onPressed,
      isNull,
    );
    expect(posts, 1);
    pending.complete(jsonResponse(jsonEncode(expense()), 201));
    await tester.pumpAndSettle();
    expect(find.text('Receita cadastrada com sucesso.'), findsOneWidget);
    expect(find.text('R\$ 35,90'), findsOneWidget);
    expect(gets, 2);
  });
  testWidgets('confirmed creation survives failed refresh', (tester) async {
    var gets = 0;
    await tester.pumpWidget(
      IncomeTestApp(
        api: api((request) async {
          if (request.method == 'POST') {
            return jsonResponse(jsonEncode(expense()), 201);
          }
          return ++gets == 1
              ? jsonResponse('{"items":[]}', 200)
              : jsonResponse('{}', 503);
        }),
      ),
    );
    await tester.pumpAndSettle();
    await fill(tester);
    await tester.tap(find.text('Salvar receita'));
    await tester.pumpAndSettle();
    expect(find.text('Receita cadastrada com sucesso.'), findsOneWidget);
    expect(
      find.textContaining(
        'Cadastro confirmado, mas a atualização da lista falhou.',
      ),
      findsOneWidget,
    );
  });
  for (final status in [422, 503]) {
    testWidgets('preserves inputs on $status', (tester) async {
      var posts = 0;
      await tester.pumpWidget(
        IncomeTestApp(
          api: api((request) async {
            if (request.method == 'GET') {
              return jsonResponse('{"items":[]}', 200);
            }
            posts++;
            return jsonResponse(
              jsonEncode({
                'errors': [
                  {'field': 'receivedDate', 'message': 'Data futura.'},
                ],
              }),
              status,
            );
          }),
        ),
      );
      await tester.pumpAndSettle();
      await fill(tester);
      await tester.tap(find.text('Salvar receita'));
      await tester.pumpAndSettle();
      expect(find.text('  Almoço  '), findsOneWidget);
      expect(
        tester
            .widget<TextFormField>(find.byType(TextFormField).at(1))
            .controller!
            .text,
        '35,90',
      );
      expect(find.text('19/12/2026'), findsOneWidget);
      expect(find.text('Receita cadastrada com sucesso.'), findsNothing);
      expect(posts, 1);
      expect(
        find.textContaining(
          status == 422 ? 'Data futura.' : 'Cadastro não confirmado.',
        ),
        findsOneWidget,
      );
    });
  }
}

http.Response jsonResponse(String body, int status) => http.Response.bytes(
  utf8.encode(body),
  status,
  headers: {'content-type': 'application/json; charset=utf-8'},
);

class IncomeTestApp extends StatelessWidget {
  final IncomesApi? api;
  const IncomeTestApp({super.key, this.api});
  @override
  Widget build(BuildContext context) => MaterialApp(
    home: Scaffold(
      body: SingleChildScrollView(child: IncomePanel(api: api)),
    ),
  );
}
