import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;

import 'income_widget_test.dart'
    show IncomeTestApp, api, expense, fill, jsonResponse;

final start = find.byKey(const ValueKey('startDate'));
final end = find.byKey(const ValueKey('endDate'));
Future<void> dates(
  WidgetTester tester, [
  String first = '01/11/2026',
  String last = '30/11/2026',
]) async {
  await tester.ensureVisible(start);
  await tester.pump();
  await tester.enterText(start, first);
  await tester.ensureVisible(end);
  await tester.pump();
  await tester.enterText(end, last);
}

Future<void> press(WidgetTester tester, String label) async {
  await tester.ensureVisible(find.text(label));
  await tester.pump();
  await tester.tap(find.text(label));
  await tester.pumpAndSettle();
}

const november = {'startDate': '2026-11-01', 'endDate': '2026-11-30'};

void main() {
  testWidgets('old completion cannot stop loading a newer period', (
    tester,
  ) async {
    final old = Completer<http.Response>();
    final latest = Completer<http.Response>();
    var requests = 0;
    await tester.pumpWidget(
      IncomeTestApp(
        api: api((_) {
          requests++;
          if (requests == 2) return old.future;
          if (requests == 3) return latest.future;
          return Future.value(jsonResponse('{"items":[]}', 200));
        }),
      ),
    );
    await tester.pumpAndSettle();
    await dates(tester);
    await tester.tap(find.text('Filtrar'));
    await tester.pump();
    await dates(tester, '01/12/2026', '31/12/2026');
    await tester.tap(find.text('Filtrar'));
    await tester.pump();
    old.complete(jsonResponse('{}', 503));
    await tester.pump();
    expect(find.byType(CircularProgressIndicator), findsOneWidget);
    expect(find.text('Tentar novamente'), findsNothing);
    latest.complete(jsonResponse('{"items":[]}', 200));
    await tester.pumpAndSettle();
    expect(find.byType(CircularProgressIndicator), findsNothing);
    expect(find.text('Nenhuma receita no período selecionado'), findsOneWidget);
  });

  testWidgets('narrow layout supports validation and clear without overflow', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(360, 800);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    await tester.pumpWidget(
      IncomeTestApp(api: api((_) async => jsonResponse('{"items":[]}', 200))),
    );
    await tester.pumpAndSettle();
    await dates(tester, '01/12/2026', '30/11/2026');
    await press(tester, 'Filtrar');
    expect(
      find.text('A data inicial deve ser menor ou igual à data final.'),
      findsOneWidget,
    );
    expect(tester.takeException(), isNull);
    await press(tester, 'Limpar filtro');
    expect(tester.takeException(), isNull);
    expect(tester.widget<TextFormField>(start).controller!.text, isEmpty);
  });

  // AC-FP-01/02/04/08/10: draft inputs do not change applied query.
  testWidgets('apply, edit, refresh and clear use the correct period', (
    tester,
  ) async {
    final queries = <Map<String, String>>[];
    await tester.pumpWidget(
      IncomeTestApp(
        api: api((request) async {
          queries.add(request.url.queryParameters);
          return jsonResponse('{"items":[]}', 200);
        }),
      ),
    );
    await tester.pumpAndSettle();
    expect(find.text('Nenhuma receita cadastrada'), findsOneWidget);
    await dates(tester);
    expect(queries, [{}]);
    await press(tester, 'Filtrar');
    expect(queries.last, november);
    expect(find.text('Nenhuma receita no período selecionado'), findsOneWidget);
    await dates(tester, '01/12/2026', '31/12/2026');
    expect(queries.length, 2);
    expect(
      find.text('Período aplicado: 01/11/2026 a 30/11/2026'),
      findsOneWidget,
    );
    await tester.tap(find.byTooltip('Atualizar receitas'));
    await tester.pumpAndSettle();
    expect(queries.last, november);
    await press(tester, 'Limpar filtro');
    expect(queries.last, isEmpty);
    expect(tester.widget<TextFormField>(start).controller!.text, isEmpty);
    expect(tester.widget<TextFormField>(end).controller!.text, isEmpty);
    expect(find.text('Nenhuma receita cadastrada'), findsOneWidget);
    final count = queries.length;
    await press(tester, 'Limpar filtro');
    expect(queries.length, count + 1);
  });

  testWidgets(
    'invalid dates stay local and clear removes errors unconditionally',
    (tester) async {
      var requests = 0;
      await tester.pumpWidget(
        IncomeTestApp(
          api: api((_) async {
            requests++;
            return jsonResponse('{"items":[]}', 200);
          }),
        ),
      );
      await tester.pumpAndSettle();
      for (final pair in [
        ('', ''),
        ('01/11/2026', ''),
        ('', '30/11/2026'),
        ('29/02/2026', '30/11/2026'),
        ('01/12/2026', '30/11/2026'),
      ]) {
        await dates(tester, pair.$1, pair.$2);
        await press(tester, 'Filtrar');
        expect(requests, 1);
        expect(find.text('Todas as receitas'), findsOneWidget);
      }
      expect(
        find.text('A data inicial deve ser menor ou igual à data final.'),
        findsOneWidget,
      );
      await press(tester, 'Limpar filtro');
      expect(requests, 2);
      expect(find.textContaining('menor ou igual'), findsNothing);
      await dates(tester, '01/01/2099', '01/01/2099');
      await press(tester, 'Filtrar');
      expect(requests, 3);
    },
  );

  for (final status in [400, 500, 503]) {
    testWidgets(
      'filter error $status hides old items and retry ignores draft edits',
      (tester) async {
        final queries = <Map<String, String>>[];
        await tester.pumpWidget(
          IncomeTestApp(
            api: api((request) async {
              queries.add(request.url.queryParameters);
              return queries.length == 1
                  ? jsonResponse(
                      jsonEncode({
                        'items': [expense()],
                      }),
                      200,
                    )
                  : jsonResponse('{}', status);
            }),
          ),
        );
        await tester.pumpAndSettle();
        await dates(tester);
        await press(tester, 'Filtrar');
        expect(find.text('Almoço'), findsNothing);
        expect(find.textContaining('Nenhuma receita'), findsNothing);
        await dates(tester, '01/12/2026', '31/12/2026');
        await press(tester, 'Tentar novamente');
        expect(queries.last, november);
        await press(tester, 'Limpar filtro');
        expect(queries.last, isEmpty);
        expect(tester.widget<TextFormField>(start).controller!.text, isEmpty);
        await press(tester, 'Tentar novamente');
        expect(queries.last, isEmpty);
      },
    );
  }

  for (final clear in [false, true]) {
    for (final oldFails in [false, true]) {
      testWidgets(
        'late ${oldFails ? 'error' : 'success'} cannot replace newer ${clear ? 'clear' : 'filter'}',
        (tester) async {
          final old = Completer<http.Response>();
          var requests = 0;
          await tester.pumpWidget(
            IncomeTestApp(
              api: api((_) async {
                if (++requests == 2) return old.future;
                return jsonResponse('{"items":[]}', 200);
              }),
            ),
          );
          await tester.pumpAndSettle();
          await dates(tester);
          await tester.tap(find.text('Filtrar'));
          await tester.pump();
          expect(find.byType(CircularProgressIndicator), findsOneWidget);
          if (clear) {
            await press(tester, 'Limpar filtro');
          } else {
            await dates(tester, '01/12/2026', '31/12/2026');
            await press(tester, 'Filtrar');
          }
          old.complete(
            oldFails
                ? jsonResponse('{}', 503)
                : jsonResponse(
                    jsonEncode({
                      'items': [expense()],
                    }),
                    200,
                  ),
          );
          await tester.pumpAndSettle();
          expect(find.text('Almoço'), findsNothing);
          expect(find.text('Tentar novamente'), findsNothing);
          expect(find.byType(CircularProgressIndicator), findsNothing);
          expect(
            find.text(
              clear
                  ? 'Todas as receitas'
                  : 'Período aplicado: 01/12/2026 a 31/12/2026',
            ),
            findsOneWidget,
          );
        },
      );
    }
  }

  // AC-FP-11/12: registration confirmation and uncertain POST recovery.
  for (final outcome in ['inside', 'outside', 'refresh failure']) {
    testWidgets('creation with active filter: $outcome', (tester) async {
      final queries = <Map<String, String>>[];
      var posts = 0;
      await tester.pumpWidget(
        IncomeTestApp(
          api: api((request) async {
            if (request.method == 'POST') {
              posts++;
              expect(request.url.hasQuery, isFalse);
              return jsonResponse(jsonEncode(expense()), 201);
            }
            queries.add(request.url.queryParameters);
            if (posts > 0 && outcome == 'refresh failure') {
              return jsonResponse('{}', 503);
            }
            return jsonResponse(
              jsonEncode({
                'items': posts > 0 && outcome == 'inside' ? [expense()] : [],
              }),
              200,
            );
          }),
        ),
      );
      await tester.pumpAndSettle();
      await dates(
        tester,
        outcome == 'inside' ? '01/12/2026' : '01/11/2026',
        outcome == 'inside' ? '31/12/2026' : '30/11/2026',
      );
      await press(tester, 'Filtrar');
      final applied = queries.last;
      await tester.ensureVisible(find.text('Nova receita'));
      await fill(tester);
      await press(tester, 'Salvar receita');
      expect(posts, 1);
      expect(queries.last, applied);
      expect(find.text('Receita cadastrada com sucesso.'), findsOneWidget);
      expect(
        find.text('Almoço'),
        outcome == 'inside' ? findsOneWidget : findsNothing,
      );
      if (outcome == 'refresh failure') {
        expect(find.textContaining('Cadastro confirmado, mas'), findsOneWidget);
      }
    });
  }

  for (final fails in [false, true]) {
    testWidgets('uncertain POST recovery uses full history, failure=$fails', (
      tester,
    ) async {
      final queries = <Map<String, String>>[];
      var posts = 0;
      await tester.pumpWidget(
        IncomeTestApp(
          api: api((request) async {
            if (request.method == 'POST') {
              posts++;
              throw http.ClientException('Lost response');
            }
            queries.add(request.url.queryParameters);
            return jsonResponse(
              fails && posts > 0 ? '{}' : '{"items":[]}',
              fails && posts > 0 ? 503 : 200,
            );
          }),
        ),
      );
      await tester.pumpAndSettle();
      await dates(tester);
      await press(tester, 'Filtrar');
      await tester.ensureVisible(find.text('Nova receita'));
      await fill(tester);
      await press(tester, 'Salvar receita');
      await press(tester, 'Consultar histórico antes de reenviar');
      expect(queries.last, isEmpty);
      expect(posts, 1);
      if (fails) {
        expect(find.text('  Almoço  '), findsOneWidget);
        expect(
          find.textContaining('Os campos foram preservados'),
          findsOneWidget,
        );
        await tester.pageBack();
        await tester.pumpAndSettle();
        expect(
          find.text('Período aplicado: 01/11/2026 a 30/11/2026'),
          findsOneWidget,
        );
        expect(
          tester.widget<TextFormField>(start).controller!.text,
          '01/11/2026',
        );
      } else {
        expect(find.text('Todas as receitas'), findsOneWidget);
        expect(tester.widget<TextFormField>(start).controller!.text, isEmpty);
        expect(find.text('Receita cadastrada com sucesso.'), findsNothing);
      }
    });
  }

  testWidgets(
    'cancel registration preserves filter and reopening starts unfiltered',
    (tester) async {
      final queries = <Map<String, String>>[];
      final service = api((request) async {
        queries.add(request.url.queryParameters);
        return jsonResponse('{"items":[]}', 200);
      });
      await tester.pumpWidget(IncomeTestApp(api: service));
      await tester.pumpAndSettle();
      await dates(tester);
      await press(tester, 'Filtrar');
      await tester.ensureVisible(find.text('Nova receita'));
      await tester.pump();
      await tester.tap(find.text('Nova receita'));
      await tester.pumpAndSettle();
      await tester.pageBack();
      await tester.pumpAndSettle();
      expect(queries.length, 2);
      expect(
        find.text('Período aplicado: 01/11/2026 a 30/11/2026'),
        findsOneWidget,
      );
      await tester.pumpWidget(const SizedBox());
      await tester.pumpWidget(IncomeTestApp(api: service));
      await tester.pumpAndSettle();
      expect(queries.last, isEmpty);
      expect(tester.widget<TextFormField>(start).controller!.text, isEmpty);
    },
  );
}
