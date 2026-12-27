import 'dart:async';
import 'dart:convert';

import 'package:fintrack/main.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;

import 'period_widget_test.dart' show dates, press;
import 'widget_test.dart'
    show api, expense, fill, jsonResponse, summaryResponse;

final monthField = find.byKey(const ValueKey('summaryMonth'));
final yearField = find.byKey(const ValueKey('summaryYear'));
final summaryPeriod = find.byKey(const ValueKey('summaryPeriod'));
final summaryTotal = find.byKey(const ValueKey('summaryTotal'));
final retrySummary = find.byKey(const ValueKey('retrySummary'));
final retryExpenses = find.byKey(const ValueKey('retryExpenses'));
final consultSummary = find.text('Consultar resumo');
final refreshSummary = find.byTooltip('Atualizar resumo');
final loadingSummary = find.text('Carregando resumo mensal…');

String? textOf(WidgetTester tester, Finder finder) =>
    tester.widget<Text>(finder).data;

Future<void> tapAction(
  WidgetTester tester,
  Finder finder, {
  bool settle = true,
}) async {
  FocusManager.instance.primaryFocus?.unfocus();
  await tester.pump();
  await Scrollable.ensureVisible(tester.element(finder), alignment: 0.5);
  await tester.pump(const Duration(milliseconds: 300));
  await tester.tap(finder);
  if (settle) {
    await tester.pumpAndSettle();
  } else {
    await tester.pump();
  }
}

// Fixed pumps allow choosing a month even while a GET is still in progress.
Future<void> editSummary(WidgetTester tester, String month, String year) async {
  await tester.ensureVisible(monthField);
  await tester.pump();
  await tester.tap(monthField);
  await tester.pump();
  await tester.pump(const Duration(milliseconds: 400));
  final option = find.text(month).last;
  await tester.ensureVisible(option);
  await tester.pump();
  await tester.tap(option);
  await tester.pump();
  await tester.pump(const Duration(milliseconds: 400));
  await tester.ensureVisible(yearField);
  await tester.pump();
  await tester.enterText(yearField, year);
  await tester.pump();
}

void main() {
  testWidgets(
    'opens with the local device month, shows loading, exact total and zero, and resets on reopening',
    (tester) async {
      final pending = Completer<http.Response>();
      final queries = <Map<String, String>>[];
      final listQueries = <Map<String, String>>[];
      late http.Request firstRequest;
      var localNow = DateTime(2026, 12, 31, 23, 59);
      final service = api(
        (request) async {
          listQueries.add(request.url.queryParameters);
          return jsonResponse('{"items":[]}', 200);
        },
        summary: (request) {
          queries.add(request.url.queryParameters);
          if (queries.length == 1) {
            firstRequest = request;
            return pending.future;
          }
          return Future.value(summaryResponse(request, '0.00'));
        },
      );
      await tester.pumpWidget(FinTrackApp(api: service, now: () => localNow));
      await tester.pump();
      expect(queries, [
        {'year': '2026', 'month': '12'},
      ]);
      expect(listQueries, [{}]);
      expect(textOf(tester, summaryPeriod), 'Dezembro de 2026');
      expect(loadingSummary, findsOneWidget);
      expect(summaryTotal, findsNothing);
      pending.complete(summaryResponse(firstRequest, '100.00'));
      await tester.pumpAndSettle();
      expect(textOf(tester, summaryTotal), 'R\$ 100,00');
      await tapAction(tester, refreshSummary);
      expect(textOf(tester, summaryTotal), 'R\$ 0,00');
      expect(retrySummary, findsNothing);
      localNow = DateTime(2027, 1, 1, 0, 1);
      await tester.pumpWidget(FinTrackApp(api: service, now: () => localNow));
      await tester.pumpAndSettle();
      expect(queries.length, 2);
      expect(textOf(tester, summaryPeriod), 'Dezembro de 2026');
      await tester.pumpWidget(const SizedBox());
      await tester.pumpWidget(FinTrackApp(api: service, now: () => localNow));
      await tester.pumpAndSettle();
      expect(queries.last, {'year': '2027', 'month': '1'});
      expect(textOf(tester, summaryPeriod), 'Janeiro de 2027');
      expect(tester.widget<TextFormField>(yearField).controller!.text, '2027');
    },
  );

  testWidgets(
    'edits month and year without applying until consultation, rejects invalid years and accepts extreme years',
    (tester) async {
      final queries = <Map<String, String>>[];
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 12, 20),
          api: api(
            (_) async => jsonResponse('{"items":[]}', 200),
            summary: (request) async {
              queries.add(request.url.queryParameters);
              return summaryResponse(
                request,
                queries.length == 1 ? '100.00' : '1999999999.98',
              );
            },
          ),
        ),
      );
      await tester.pumpAndSettle();
      await editSummary(tester, 'Novembro', '0000');
      expect(queries.length, 1);
      expect(textOf(tester, summaryPeriod), 'Dezembro de 2026');
      expect(textOf(tester, summaryTotal), 'R\$ 100,00');
      for (final year in ['', '0000', '202', '10000', ' 2026', '２０２６']) {
        await tester.enterText(yearField, year);
        await tapAction(tester, consultSummary);
        expect(find.text('Use 0001–9999.'), findsOneWidget);
        expect(queries.length, 1);
        expect(textOf(tester, summaryPeriod), 'Dezembro de 2026');
      }
      await tester.enterText(yearField, '0001');
      await tapAction(tester, consultSummary);
      expect(queries.last, {'year': '0001', 'month': '11'});
      expect(textOf(tester, summaryPeriod), 'Novembro de 0001');
      expect(textOf(tester, summaryTotal), 'R\$ 1999999999,98');
      await editSummary(tester, 'Dezembro', '9999');
      await tapAction(tester, consultSummary);
      expect(queries.last, {'year': '9999', 'month': '12'});
      expect(textOf(tester, summaryPeriod), 'Dezembro de 9999');
      expect(find.text('Use 0001–9999.'), findsNothing);
    },
  );

  testWidgets(
    'failed summary hides the old total and retry and refresh use the applied period',
    (tester) async {
      final queries = <Map<String, String>>[];
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 12, 20),
          api: api(
            (_) async => jsonResponse('{"items":[]}', 200),
            summary: (request) async {
              queries.add(request.url.queryParameters);
              if (queries.length == 2) return jsonResponse('{}', 503);
              return summaryResponse(
                request,
                queries.length == 1 ? '100.00' : '0.00',
              );
            },
          ),
        ),
      );
      await tester.pumpAndSettle();
      await editSummary(tester, 'Novembro', '2025');
      await tapAction(tester, consultSummary);
      expect(textOf(tester, summaryPeriod), 'Novembro de 2025');
      expect(summaryTotal, findsNothing);
      expect(
        find.textContaining('Não foi possível carregar o resumo mensal'),
        findsOneWidget,
      );
      expect(retrySummary, findsOneWidget);
      expect(retryExpenses, findsNothing);
      await editSummary(tester, 'Dezembro', '2099');
      await tapAction(tester, retrySummary);
      expect(queries.last, {'year': '2025', 'month': '11'});
      expect(textOf(tester, summaryPeriod), 'Novembro de 2025');
      expect(textOf(tester, summaryTotal), 'R\$ 0,00');
      expect(tester.widget<TextFormField>(yearField).controller!.text, '2099');
      expect(tester.state<FormFieldState<int>>(monthField).value, 12);
      await tapAction(tester, refreshSummary);
      expect(queries.last, {'year': '2025', 'month': '11'});
    },
  );

  testWidgets(
    'only the latest request can set total, loading or error across A-B-A, retries and disposal',
    (tester) async {
      final requests = <http.Request>[];
      final responses = <Completer<http.Response>>[];
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 12, 20),
          api: api(
            (_) async => jsonResponse('{"items":[]}', 200),
            summary: (request) {
              requests.add(request);
              final pending = Completer<http.Response>();
              responses.add(pending);
              return pending.future;
            },
          ),
        ),
      );
      await tester.pump();
      await editSummary(tester, 'Novembro', '2026');
      await tapAction(tester, consultSummary, settle: false);
      expect(textOf(tester, summaryPeriod), 'Novembro de 2026');
      expect(summaryTotal, findsNothing);
      await editSummary(tester, 'Dezembro', '2026');
      await tapAction(tester, consultSummary, settle: false);
      expect(textOf(tester, summaryPeriod), 'Dezembro de 2026');
      expect(requests.map((request) => request.url.queryParameters['month']), [
        '12',
        '11',
        '12',
      ]);
      responses[1].complete(jsonResponse('{}', 503));
      await tester.pump();
      expect(loadingSummary, findsOneWidget);
      expect(retrySummary, findsNothing);
      responses[2].complete(summaryResponse(requests[2], '20.00'));
      await tester.pumpAndSettle();
      expect(textOf(tester, summaryTotal), 'R\$ 20,00');
      responses[0].complete(summaryResponse(requests[0], '100.00'));
      await tester.pumpAndSettle();
      expect(textOf(tester, summaryTotal), 'R\$ 20,00');

      await tapAction(tester, refreshSummary, settle: false);
      expect(summaryTotal, findsNothing);
      await tapAction(tester, refreshSummary, settle: false);
      responses[4].complete(summaryResponse(requests[4], '0.30'));
      await tester.pumpAndSettle();
      responses[3].complete(jsonResponse('{}', 500));
      await tester.pumpAndSettle();
      expect(textOf(tester, summaryTotal), 'R\$ 0,30');
      expect(retrySummary, findsNothing);
      await tapAction(tester, refreshSummary, settle: false);
      await tester.pumpWidget(const SizedBox());
      responses[5].complete(summaryResponse(requests[5], '10.00'));
      await tester.pumpAndSettle();
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'list filter and summary requests and loading states are independent',
    (tester) async {
      final listQueries = <Map<String, String>>[];
      final summaryQueries = <Map<String, String>>[];
      final pending = Completer<http.Response>();
      late http.Request pendingRequest;
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 11, 20),
          api: api(
            (request) async {
              listQueries.add(request.url.queryParameters);
              return jsonResponse('{"items":[]}', 200);
            },
            summary: (request) {
              summaryQueries.add(request.url.queryParameters);
              if (summaryQueries.length == 2) {
                pendingRequest = request;
                return pending.future;
              }
              return Future.value(summaryResponse(request, '100.00'));
            },
          ),
        ),
      );
      await tester.pumpAndSettle();
      await dates(tester, '01/12/2026', '31/12/2026');
      await press(tester, 'Filtrar');
      expect(listQueries.last, {
        'startDate': '2026-12-01',
        'endDate': '2026-12-31',
      });
      expect(summaryQueries, [
        {'year': '2026', 'month': '11'},
      ]);
      await tester.ensureVisible(summaryPeriod);
      expect(textOf(tester, summaryTotal), 'R\$ 100,00');
      await editSummary(tester, 'Outubro', '2026');
      await tapAction(tester, consultSummary, settle: false);
      expect(listQueries.length, 2);
      expect(summaryQueries.last, {'year': '2026', 'month': '10'});
      expect(textOf(tester, summaryPeriod), 'Outubro de 2026');
      expect(summaryTotal, findsNothing);
      await tapAction(tester, find.text('Limpar filtro'), settle: false);
      expect(listQueries.last, isEmpty);
      expect(summaryQueries.length, 2);
      pending.complete(summaryResponse(pendingRequest, '20.00'));
      await tester.pumpAndSettle();
      await tester.ensureVisible(summaryPeriod);
      expect(textOf(tester, summaryPeriod), 'Outubro de 2026');
      expect(textOf(tester, summaryTotal), 'R\$ 20,00');
      expect(find.text('Todas as despesas'), findsOneWidget);
    },
  );

  for (final (inside, summaryFails, listFails) in [
    (true, false, false),
    (false, false, true),
    (true, true, false),
    (false, true, true),
  ]) {
    testWidgets(
      'confirmed create refreshes selected summary and list independently: inside=$inside summaryFails=$summaryFails listFails=$listFails',
      (tester) async {
        final listQueries = <Map<String, String>>[];
        final summaryQueries = <Map<String, String>>[];
        var posts = 0;
        final selectedMonth = inside ? '12' : '11';
        final selectedName = inside ? 'Dezembro' : 'Novembro';
        await tester.pumpWidget(
          FinTrackApp(
            now: () => DateTime(2026, int.parse(selectedMonth), 20),
            api: api(
              (request) async {
                if (request.method == 'POST') {
                  posts++;
                  return jsonResponse(jsonEncode(expense()), 201);
                }
                listQueries.add(request.url.queryParameters);
                if (posts > 0 && listFails && listQueries.length == 3) {
                  return jsonResponse('{}', 503);
                }
                return jsonResponse(
                  jsonEncode({
                    'items': posts > 0 && !inside ? [expense()] : [],
                  }),
                  200,
                );
              },
              summary: (request) async {
                summaryQueries.add(request.url.queryParameters);
                if (posts > 0 && summaryFails && summaryQueries.length == 2) {
                  return jsonResponse('{}', 503);
                }
                return summaryResponse(
                  request,
                  posts > 0 && inside ? '45.90' : '10.00',
                );
              },
            ),
          ),
        );
        await tester.pumpAndSettle();
        // Leave edits unapplied so the post-create refresh must use the applied pair.
        await editSummary(tester, inside ? 'Novembro' : 'Dezembro', '2099');
        await dates(
          tester,
          inside ? '01/11/2026' : '01/12/2026',
          inside ? '30/11/2026' : '31/12/2026',
        );
        await press(tester, 'Filtrar');
        final appliedFilter = listQueries.last;
        await fill(tester);
        await press(tester, 'Salvar despesa');
        expect(posts, 1);
        expect(listQueries.last, appliedFilter);
        expect(summaryQueries, [
          {'year': '2026', 'month': selectedMonth},
          {'year': '2026', 'month': selectedMonth},
        ]);
        expect(find.text('Despesa cadastrada com sucesso.'), findsOneWidget);
        expect(textOf(tester, summaryPeriod), '$selectedName de 2026');
        expect(
          tester.widget<TextFormField>(yearField).controller!.text,
          '2099',
        );
        if (summaryFails) {
          expect(summaryTotal, findsNothing);
          expect(retrySummary, findsOneWidget);
          await tapAction(tester, retrySummary);
          expect(summaryQueries.last, {'year': '2026', 'month': selectedMonth});
          expect(listQueries.length, 3);
        }
        expect(
          textOf(tester, summaryTotal),
          inside ? 'R\$ 45,90' : 'R\$ 10,00',
        );
        if (listFails) {
          await tester.scrollUntilVisible(
            retryExpenses,
            180,
            scrollable: find
                .byWidgetPredicate(
                  (widget) =>
                      widget is Scrollable &&
                      widget.axisDirection == AxisDirection.down,
                )
                .first,
          );
          expect(retryExpenses, findsOneWidget);
          final summaryCount = summaryQueries.length;
          await tapAction(tester, retryExpenses);
          expect(listQueries.last, appliedFilter);
          expect(summaryQueries.length, summaryCount);
        }
        expect(posts, 1);
      },
    );
  }

  testWidgets('post-create summary supersedes a pending previous query', (
    tester,
  ) async {
    final old = Completer<http.Response>();
    late http.Request oldRequest;
    var summaries = 0;
    var posts = 0;
    await tester.pumpWidget(
      FinTrackApp(
        now: () => DateTime(2026, 12, 20),
        api: api(
          (request) async {
            if (request.method == 'POST') {
              posts++;
              return jsonResponse(jsonEncode(expense()), 201);
            }
            return jsonResponse('{"items":[]}', 200);
          },
          summary: (request) {
            if (++summaries == 1) {
              oldRequest = request;
              return old.future;
            }
            return Future.value(summaryResponse(request, '35.90'));
          },
        ),
      ),
    );
    await tester.pump();
    await fill(tester);
    await press(tester, 'Salvar despesa');
    expect(textOf(tester, summaryTotal), 'R\$ 35,90');
    old.complete(summaryResponse(oldRequest, '0.00'));
    await tester.pumpAndSettle();
    expect(textOf(tester, summaryTotal), 'R\$ 35,90');
    expect(find.text('Despesa cadastrada com sucesso.'), findsOneWidget);
    expect(posts, 1);
    expect(summaries, 2);
  });

  testWidgets(
    'cancel and uncertain creation recovery preserve the selected summary',
    (tester) async {
      final summaryQueries = <Map<String, String>>[];
      final listQueries = <Map<String, String>>[];
      var posts = 0;
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 12, 20),
          api: api(
            (request) async {
              if (request.method == 'POST') {
                posts++;
                throw http.ClientException('Lost response');
              }
              listQueries.add(request.url.queryParameters);
              return jsonResponse('{"items":[]}', 200);
            },
            summary: (request) async {
              summaryQueries.add(request.url.queryParameters);
              return summaryResponse(request, '100.00');
            },
          ),
        ),
      );
      await tester.pumpAndSettle();
      await editSummary(tester, 'Novembro', '2025');
      await tapAction(tester, consultSummary);
      await dates(tester);
      await press(tester, 'Filtrar');
      await tester.ensureVisible(find.text('Nova despesa'));
      await tapAction(tester, find.text('Nova despesa'));
      await tester.pageBack();
      await tester.pumpAndSettle();
      expect(summaryQueries.length, 2);
      expect(textOf(tester, summaryPeriod), 'Novembro de 2025');
      await fill(tester);
      await press(tester, 'Salvar despesa');
      await press(tester, 'Consultar histórico antes de reenviar');
      expect(posts, 1);
      expect(listQueries.last, isEmpty);
      expect(summaryQueries.length, 2);
      expect(textOf(tester, summaryPeriod), 'Novembro de 2025');
      expect(textOf(tester, summaryTotal), 'R\$ 100,00');
      expect(find.text('Despesa cadastrada com sucesso.'), findsNothing);
    },
  );

  testWidgets(
    'narrow screen displays totals beyond exact JavaScript integer cents',
    (tester) async {
      tester.view.physicalSize = const Size(360, 800);
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);
      await tester.pumpWidget(
        FinTrackApp(
          now: () => DateTime(2026, 12, 20),
          api: api(
            (_) async => jsonResponse('{"items":[]}', 200),
            summary: (request) async =>
                summaryResponse(request, '90071992547409.93'),
          ),
        ),
      );
      await tester.pumpAndSettle();
      expect(textOf(tester, summaryTotal), 'R\$ 90071992547409,93');
      expect(
        tester
            .widget<DropdownButtonFormField<int>>(monthField)
            .decoration
            .labelText,
        'Mês',
      );
      await tester.enterText(yearField, '0000');
      await tapAction(tester, consultSummary);
      expect(find.text('Use 0001–9999.'), findsOneWidget);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets('keyboard traversal submits the edited summary year', (
    tester,
  ) async {
    final queries = <Map<String, String>>[];
    await tester.pumpWidget(
      FinTrackApp(
        now: () => DateTime(2026, 12, 20),
        api: api(
          (_) async => jsonResponse('{"items":[]}', 200),
          summary: (request) async {
            queries.add(request.url.queryParameters);
            return summaryResponse(request, '0.00');
          },
        ),
      ),
    );
    await tester.pumpAndSettle();
    await tester.enterText(yearField, '2099');
    expect(queries.length, 1);
    await tester.sendKeyEvent(LogicalKeyboardKey.tab);
    await tester.pump();
    await tester.sendKeyEvent(LogicalKeyboardKey.enter);
    await tester.pumpAndSettle();
    expect(queries.last, {'year': '2099', 'month': '12'});
    expect(textOf(tester, summaryPeriod), 'Dezembro de 2099');
    expect(textOf(tester, summaryTotal), 'R\$ 0,00');
  });
}
