import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:fintrack/features/expenses/expenses_api.dart';
import 'package:fintrack/features/expenses/expenses_page.dart';
import 'package:fintrack/features/incomes/incomes_api.dart';
import 'package:fintrack/features/incomes/income_panel.dart';

import 'entry_editing_api_test.dart' show record, recordId, response, tag;

Future<void> press(WidgetTester tester, Finder finder) async {
  tester.testTextInput.hide();
  FocusManager.instance.primaryFocus?.unfocus();
  await tester.pumpAndSettle();
  await Scrollable.ensureVisible(tester.element(finder), alignment: 0.5);
  await tester.pumpAndSettle();
  await tester.tap(finder);
  await tester.pumpAndSettle();
}

Future<void> openForm(
  WidgetTester tester,
  bool income,
  Future<http.Response> Function(http.Request) handler,
) async {
  final client = MockClient(handler);
  await tester.pumpWidget(
    MaterialApp(
      home: Builder(
        builder: (context) => Scaffold(
          body: TextButton(
            onPressed: () => Navigator.push(
              context,
              MaterialPageRoute(
                builder: (_) => income
                    ? IncomeForm(
                        api: IncomesApi(
                          client: client,
                          baseUrl: 'http://localhost',
                        ),
                        refresh: () async => true,
                        recordId: recordId,
                      )
                    : ExpenseForm(
                        api: ExpensesApi(
                          client: client,
                          baseUrl: 'http://localhost',
                        ),
                        refresh: () async => true,
                        recordId: recordId,
                      ),
              ),
            ),
            child: const Text('Abrir edição'),
          ),
        ),
      ),
    ),
  );
  await tester.tap(find.text('Abrir edição'));
  await tester.pump();
  await tester.pump(const Duration(milliseconds: 400));
}

void main() {
  for (final income in [false, true]) {
    group(income ? 'income form' : 'expense form', () {
      testWidgets('A-B-A GET generations ignore old data and finally blocks', (
        tester,
      ) async {
        const secondId = '00000000-0000-4000-8000-000000000002';
        final selected = ValueNotifier(recordId);
        addTearDown(selected.dispose);
        final oldA = Completer<http.Response>();
        final oldB = Completer<http.Response>();
        final newA = Completer<http.Response>();
        var aReads = 0;
        final client = MockClient((r) {
          if (r.url.path.endsWith(secondId)) return oldB.future;
          return ++aReads == 1 ? oldA.future : newA.future;
        });
        await tester.pumpWidget(
          MaterialApp(
            home: ValueListenableBuilder(
              valueListenable: selected,
              builder: (_, id, _) => income
                  ? IncomeForm(
                      api: IncomesApi(
                        client: client,
                        baseUrl: 'http://localhost',
                      ),
                      refresh: () async => true,
                      recordId: id,
                    )
                  : ExpenseForm(
                      api: ExpensesApi(
                        client: client,
                        baseUrl: 'http://localhost',
                      ),
                      refresh: () async => true,
                      recordId: id,
                    ),
            ),
          ),
        );
        await tester.pump();
        selected.value = secondId;
        await tester.pump();
        selected.value = recordId;
        await tester.pump();
        oldB.complete(
          response(
            {...record(income), 'id': secondId, 'description': 'B antigo'},
            200,
            etag: tag(income).replaceAll(recordId, secondId),
          ),
        );
        oldA.complete(
          response(
            {...record(income), 'description': 'A antigo'},
            200,
            etag: tag(income),
          ),
        );
        await tester.pump();
        expect(find.text('Carregando lançamento…'), findsOneWidget);
        expect(find.text('A antigo'), findsNothing);
        expect(find.text('B antigo'), findsNothing);
        newA.complete(
          response(
            {...record(income), 'description': 'A atual'},
            200,
            etag: tag(income, 2),
          ),
        );
        await tester.pumpAndSettle();
        expect(find.text('A atual'), findsOneWidget);
        expect(find.text('Carregando lançamento…'), findsNothing);
      });

      testWidgets(
        'late PUT cannot close or publish errors in a different record',
        (tester) async {
          const secondId = '00000000-0000-4000-8000-000000000002';
          final selected = ValueNotifier(recordId);
          addTearDown(selected.dispose);
          final pending = Completer<http.Response>();
          final client = MockClient((r) async {
            if (r.method == 'PUT') return pending.future;
            final second = r.url.path.endsWith(secondId);
            return response(
              {
                ...record(income),
                'id': second ? secondId : recordId,
                'description': second ? 'Registro B' : 'Registro A',
              },
              200,
              etag: second
                  ? tag(income).replaceAll(recordId, secondId)
                  : tag(income),
            );
          });
          await tester.pumpWidget(
            MaterialApp(
              home: ValueListenableBuilder(
                valueListenable: selected,
                builder: (_, id, _) => income
                    ? IncomeForm(
                        api: IncomesApi(
                          client: client,
                          baseUrl: 'http://localhost',
                        ),
                        refresh: () async => true,
                        recordId: id,
                      )
                    : ExpenseForm(
                        api: ExpensesApi(
                          client: client,
                          baseUrl: 'http://localhost',
                        ),
                        refresh: () async => true,
                        recordId: id,
                      ),
              ),
            ),
          );
          await tester.pumpAndSettle();
          await tester.ensureVisible(find.text('Salvar alterações'));
          await tester.tap(find.text('Salvar alterações'));
          await tester.pump();
          selected.value = secondId;
          await tester.pumpAndSettle();
          expect(find.text('Registro B'), findsOneWidget);
          pending.complete(
            response({
              'errors': [
                {'field': 'amount', 'message': 'Erro do registro A'},
              ],
            }, 422),
          );
          await tester.pumpAndSettle();
          expect(find.text('Registro B'), findsOneWidget);
          expect(find.text('Erro do registro A'), findsNothing);
          expect(
            tester
                .widget<FilledButton>(
                  find.widgetWithText(FilledButton, 'Salvar alterações'),
                )
                .onPressed,
            isNotNull,
          );
          expect(tester.takeException(), isNull);
        },
      );

      testWidgets(
        'loads current data before enabling save and cancels without PUT',
        (tester) async {
          final pending = Completer<http.Response>();
          var writes = 0;
          await openForm(tester, income, (r) async {
            if (r.method == 'PUT') writes++;
            return pending.future;
          });
          expect(find.text('Carregando lançamento…'), findsOneWidget);
          expect(
            tester
                .widget<FilledButton>(
                  find.widgetWithText(FilledButton, 'Salvar alterações'),
                )
                .onPressed,
            isNull,
          );
          pending.complete(
            response(
              {...record(income), 'description': 'Atual no servidor'},
              200,
              etag: tag(income),
            ),
          );
          await tester.pumpAndSettle();
          expect(find.text('Atual no servidor'), findsOneWidget);
          expect(find.text('0,10'), findsOneWidget);
          expect(find.text('19/12/2026'), findsOneWidget);
          await tester.enterText(find.byType(TextFormField).first, 'Rascunho');
          await press(tester, find.text('Cancelar'));
          expect(find.text('Abrir edição'), findsOneWidget);
          expect(writes, 0);
        },
      );

      testWidgets(
        'failed initial read retries and missing record cannot save',
        (tester) async {
          var reads = 0;
          await openForm(tester, income, (_) async {
            reads++;
            return reads == 1 ? response({}, 503) : response({}, 404);
          });
          expect(
            find.textContaining('Não foi possível carregar'),
            findsOneWidget,
          );
          await press(tester, find.text('Tentar novamente'));
          expect(
            find.text('O lançamento solicitado não foi encontrado.'),
            findsOneWidget,
          );
          expect(
            tester
                .widget<FilledButton>(
                  find.widgetWithText(FilledButton, 'Salvar alterações'),
                )
                .onPressed,
            isNull,
          );
          expect(reads, 2);
        },
      );

      testWidgets(
        'single PUT while saving and exit is blocked until completion',
        (tester) async {
          var writes = 0;
          final pending = Completer<http.Response>();
          await openForm(tester, income, (r) async {
            if (r.method == 'GET') {
              return response(record(income), 200, etag: tag(income));
            }
            writes++;
            expect(r.headers['If-Match'], tag(income));
            return pending.future;
          });
          await tester.pumpAndSettle();
          await tester.enterText(find.byType(TextFormField).at(1), '0,20');
          await tester.ensureVisible(find.text('Salvar alterações'));
          await tester.tap(find.text('Salvar alterações'));
          await tester.pump();
          expect(find.text('Salvando…'), findsOneWidget);
          expect(
            tester
                .widget<TextButton>(find.widgetWithText(TextButton, 'Cancelar'))
                .onPressed,
            isNull,
          );
          await tester.binding.handlePopRoute();
          await tester.pump();
          expect(find.text('Salvando…'), findsOneWidget);
          expect(writes, 1);
          pending.complete(
            response({...record(income), 'amount': '0.20'}, 200),
          );
          await tester.pumpAndSettle();
          expect(find.text('Abrir edição'), findsOneWidget);
          expect(writes, 1);
        },
      );

      testWidgets(
        '422 keeps typed fields and shows field rejection without writing again',
        (tester) async {
          var writes = 0;
          await openForm(tester, income, (r) async {
            if (r.method == 'GET') {
              return response(record(income), 200, etag: tag(income));
            }
            writes++;
            return response({
              'errors': [
                {
                  'field': 'amount',
                  'message': 'Valor rejeitado pelo servidor.',
                },
              ],
            }, 422);
          });
          await tester.pumpAndSettle();
          await tester.enterText(
            find.byType(TextFormField).first,
            'Não perder',
          );
          await press(tester, find.text('Salvar alterações'));
          expect(find.text('Não perder'), findsOneWidget);
          expect(find.text('Valor rejeitado pelo servidor.'), findsOneWidget);
          expect(writes, 1);
        },
      );

      testWidgets(
        'conflict preserves draft and replaces it only after confirmation and successful GET',
        (tester) async {
          var reads = 0, writes = 0;
          await openForm(tester, income, (r) async {
            if (r.method == 'PUT') {
              writes++;
              return response({}, 412);
            }
            reads++;
            if (reads == 2) return response({}, 503);
            return response(
              {
                ...record(income),
                'description': reads == 1 ? 'Atual' : 'Vencedor',
              },
              200,
              etag: tag(income, reads == 1 ? 0 : 1),
            );
          });
          await tester.pumpAndSettle();
          await tester.enterText(
            find.byType(TextFormField).first,
            'Meu rascunho',
          );
          await press(tester, find.text('Salvar alterações'));
          expect(find.text('Meu rascunho'), findsOneWidget);
          expect(
            find.textContaining('alterado por outro cliente'),
            findsOneWidget,
          );
          expect(
            tester
                .widget<FilledButton>(
                  find.widgetWithText(FilledButton, 'Salvar alterações'),
                )
                .onPressed,
            isNull,
          );
          await press(tester, find.text('Carregar versão atual'));
          expect(find.text('Substituir rascunho?'), findsOneWidget);
          await press(tester, find.text('Manter rascunho'));
          expect(reads, 1);
          expect(find.text('Meu rascunho'), findsOneWidget);
          await press(tester, find.text('Carregar versão atual'));
          await press(
            tester,
            find.widgetWithText(FilledButton, 'Carregar versão atual'),
          );
          expect(find.text('Meu rascunho'), findsOneWidget);
          expect(reads, 2);
          expect(writes, 1);
          await press(tester, find.text('Carregar versão atual'));
          await press(
            tester,
            find.widgetWithText(FilledButton, 'Carregar versão atual'),
          );
          expect(find.text('Vencedor'), findsOneWidget);
          expect(find.text('Meu rascunho'), findsNothing);
          expect(
            tester
                .widget<FilledButton>(
                  find.widgetWithText(FilledButton, 'Salvar alterações'),
                )
                .onPressed,
            isNotNull,
          );
          expect(writes, 1);
          expect(reads, 3);
        },
      );

      testWidgets(
        'uncertain PUT keeps draft and recovery does not claim success or repeat PUT',
        (tester) async {
          var reads = 0, writes = 0;
          await openForm(tester, income, (r) async {
            if (r.method == 'PUT') {
              writes++;
              throw http.ClientException('lost response');
            }
            reads++;
            return response(record(income), 200, etag: tag(income, reads - 1));
          });
          await tester.pumpAndSettle();
          await tester.enterText(
            find.byType(TextFormField).first,
            'Não perder',
          );
          await press(tester, find.text('Salvar alterações'));
          expect(find.text('Não perder'), findsOneWidget);
          expect(find.textContaining('Edição não confirmada'), findsOneWidget);
          expect(find.textContaining('Cancelar não reverte'), findsOneWidget);
          await press(tester, find.text('Carregar versão atual'));
          await press(
            tester,
            find.widgetWithText(FilledButton, 'Carregar versão atual'),
          );
          expect(
            find.textContaining('A consulta não confirma a tentativa anterior'),
            findsOneWidget,
          );
          expect(writes, 1);
          expect(reads, 2);
        },
      );

      testWidgets('late GET after cancel cannot populate a disposed form', (
        tester,
      ) async {
        final pending = Completer<http.Response>();
        await openForm(tester, income, (_) => pending.future);
        await press(tester, find.text('Cancelar'));
        pending.complete(response(record(income), 200, etag: tag(income)));
        await tester.pumpAndSettle();
        expect(tester.takeException(), isNull);
        expect(find.text('Abrir edição'), findsOneWidget);
      });

      for (final listFails in [false, true]) {
        testWidgets(
          'confirmed edit preserves periods and success with failed summary; listFails=$listFails',
          (tester) async {
            var writes = 0;
            final lists = <http.Request>[], summaries = <http.Request>[];
            final type = income ? 'incomes' : 'expenses';
            final service = ExpensesApi(
              baseUrl: 'http://localhost',
              client: MockClient((r) async {
                if (r.url.path.endsWith('financial-summary')) {
                  summaries.add(r);
                  if (writes > 0) return response({}, 503);
                  return response({
                    'year': int.parse(r.url.queryParameters['year']!),
                    'month': int.parse(r.url.queryParameters['month']!),
                    'incomeTotal': '0.10',
                    'expenseTotal': '0.10',
                    'balance': '0.00',
                    'currency': 'BRL',
                  }, 200);
                }
                if (r.url.path.endsWith('/$recordId')) {
                  if (r.method == 'GET') {
                    return response(record(income), 200, etag: tag(income));
                  }
                  writes++;
                  return response({
                    ...record(income),
                    income ? 'receivedDate' : 'expenseDate': '2026-11-30',
                  }, 200);
                }
                lists.add(r);
                if (!r.url.path.endsWith('/$type')) {
                  return response({'items': []}, 200);
                }
                if (writes > 0) {
                  return response(
                    listFails ? {} : {'items': []},
                    listFails ? 503 : 200,
                  );
                }
                return response({
                  'items': [record(income)],
                }, 200);
              }),
            );
            await tester.pumpWidget(
              MaterialApp(
                home: ExpensesPage(
                  api: service,
                  now: () => DateTime(2026, 12, 20),
                ),
              ),
            );
            await tester.pumpAndSettle();
            if (income) await press(tester, find.text('Receitas'));
            await tester.enterText(
              find.byKey(const ValueKey('startDate')),
              '01/12/2026',
            );
            await tester.enterText(
              find.byKey(const ValueKey('endDate')),
              '31/12/2026',
            );
            await press(tester, find.text('Filtrar'));
            await tester.enterText(
              find.byKey(const ValueKey('startDate')),
              '02/12/2026',
            );
            await tester.enterText(
              find.byKey(const ValueKey('summaryYear')),
              '2025',
            );
            final otherLists = lists
                .where((r) => !r.url.path.endsWith('/$type'))
                .length;
            await press(tester, find.text('Editar'));
            await tester.enterText(
              find.byType(TextFormField).at(2),
              '30/11/2026',
            );
            await press(tester, find.text('Salvar alterações'));
            expect(
              find.text(
                income
                    ? 'Receita atualizada com sucesso.'
                    : 'Despesa atualizada com sucesso.',
              ),
              findsOneWidget,
            );
            expect(
              find.textContaining('Não foi possível carregar o resumo mensal'),
              findsOneWidget,
            );
            expect(lists.last.url.queryParameters, {
              'startDate': '2026-12-01',
              'endDate': '2026-12-31',
            });
            expect(summaries.last.url.queryParameters, {
              'year': '2026',
              'month': '12',
            });
            expect(
              lists.where((r) => !r.url.path.endsWith('/$type')).length,
              otherLists,
            );
            expect(
              tester
                  .widget<TextFormField>(
                    find.byKey(const ValueKey('startDate')),
                  )
                  .controller!
                  .text,
              '02/12/2026',
            );
            expect(
              tester
                  .widget<TextFormField>(
                    find.byKey(const ValueKey('summaryYear')),
                  )
                  .controller!
                  .text,
              '2025',
            );
            expect(
              find.textContaining(
                listFails
                    ? 'Edição confirmada, mas a atualização da lista falhou.'
                    : income
                    ? 'Nenhuma receita no período selecionado'
                    : 'Nenhuma despesa no período selecionado',
              ),
              findsOneWidget,
            );
            expect(writes, 1);
          },
        );
      }
    });
  }
}
