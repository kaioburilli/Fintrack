import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:integration_test/integration_test.dart';
import 'package:fintrack/features/expenses/expenses_api.dart';
import 'package:fintrack/features/expenses/expenses_page.dart';
import 'package:fintrack/features/incomes/income_panel.dart';
import 'package:fintrack/features/incomes/incomes_api.dart';

// Opt-in live test: creates identifiable fictitious records and preserves them.
// Run only against the controlled local demonstration, never production.
void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();
  const baseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://127.0.0.1:8080',
  );
  const liveExpenseId = String.fromEnvironment('LIVE_EXPENSE_ID');
  const liveIncomeId = String.fromEnvironment('LIVE_INCOME_ID');
  if (liveExpenseId.isNotEmpty && liveIncomeId.isNotEmpty) {
    testWidgets('live web changes visible on Android', (tester) async {
      final client = http.Client();
      addTearDown(client.close);
      final expenses = ExpensesApi(client: client, baseUrl: baseUrl);
      final incomes = IncomesApi(client: client, baseUrl: baseUrl);
      final expense = await expenses.getById(liveExpenseId);
      final income = await incomes.getById(liveIncomeId);
      expect(expense.record.description, startsWith('Validacao006'));
      expect(income.record.description, startsWith('Validacao006'));
      await tester.pumpWidget(MaterialApp(home: ExpensesPage(api: expenses)));
      await tester.pumpAndSettle();
      await waitFor(tester, find.text(expense.record.description));
      await editItem(tester, expense.record.description);
      expect(
        find.text(expense.record.amount.replaceAll('.', ',')),
        findsOneWidget,
      );
      await press(tester, find.text('Cancelar'));
      await press(tester, find.text('Receitas'));
      await waitFor(tester, find.text(income.record.description));
      await editItem(tester, income.record.description);
      expect(
        find.text(income.record.amount.replaceAll('.', ',')),
        findsOneWidget,
      );
      await press(tester, find.text('Cancelar'));
      expect((await expenses.getById(liveExpenseId)).etag, expense.etag);
      expect((await incomes.getById(liveIncomeId)).etag, income.etag);
      debugPrint(
        'LIVE_WEB_ANDROID_PASS expense=$liveExpenseId amount=${expense.record.amount} income=$liveIncomeId amount=${income.record.amount} cancel=no-write',
      );
      await tester.pumpWidget(const SizedBox.shrink());
      await tester.pumpAndSettle();
    });
  }
  for (final income in [false, true]) {
    testWidgets(
      'live ${income ? 'income' : 'expense'} edit, cancel, conflict, filter and month',
      (tester) async {
        final client = http.Client();
        addTearDown(client.close);
        final expenses = ExpensesApi(client: client, baseUrl: baseUrl);
        final incomes = IncomesApi(client: client, baseUrl: baseUrl);
        final prefix =
            'Validacao006 ${income ? 'receita' : 'despesa'} ${DateTime.now().millisecondsSinceEpoch}';
        final dateField = income ? 'receivedDate' : 'expenseDate';
        final input = {
          'description': prefix,
          'category': income ? 'SALARIO' : 'OUTROS',
          'amount': '0.10',
          dateField: '2026-10-15',
        };
        final id = income
            ? (await incomes.create(input)).id
            : (await expenses.create(input)).id;
        Future<dynamic> current() async =>
            income ? await incomes.getById(id) : await expenses.getById(id);
        Future<void> update(Map<String, String> data, String tag) async {
          if (income) {
            await incomes.update(id, data, tag);
          } else {
            await expenses.update(id, data, tag);
          }
        }

        await tester.pumpWidget(
          MaterialApp(
            home: ExpensesPage(
              api: expenses,
              now: () => DateTime(2026, 10, 20),
            ),
          ),
        );
        await tester.pumpAndSettle();
        if (income) await press(tester, find.text('Receitas'));
        await waitFor(tester, find.text(prefix));
        await tester.enterText(
          find.byKey(const ValueKey('startDate')),
          '15/10/2026',
        );
        await tester.enterText(
          find.byKey(const ValueKey('endDate')),
          '15/10/2026',
        );
        await press(tester, find.text('Filtrar'));
        await waitFor(tester, find.text(prefix));
        final beforeCancel = await current();
        await editItem(tester, prefix);
        await tester.enterText(
          find.byType(TextFormField).first,
          '$prefix cancelada',
        );
        await press(tester, find.text('Cancelar'));
        expect((await current()).etag, beforeCancel.etag);
        expect((await current()).record.description, prefix);

        await editItem(tester, prefix);
        final draft = '$prefix rascunho';
        await tester.enterText(find.byType(TextFormField).first, draft);
        // Another HTTP client commits while the real app holds the old ETag.
        await update({
          ...input,
          'description': '$prefix concorrente',
          'amount': '0.30',
        }, beforeCancel.etag);
        await press(tester, find.text('Salvar alterações'));
        await waitFor(
          tester,
          find.textContaining('alterado por outro cliente'),
        );
        expect(find.text(draft), findsOneWidget);
        expect((await current()).record.description, '$prefix concorrente');
        await press(tester, find.text('Carregar versão atual'));
        await press(
          tester,
          find.widgetWithText(FilledButton, 'Carregar versão atual'),
        );
        await waitFor(tester, find.text('$prefix concorrente'));
        final savedDescription = '$prefix Android';
        await tester.enterText(
          find.byType(TextFormField).first,
          savedDescription,
        );
        await tester.enterText(find.byType(TextFormField).at(1), '0,20');
        await press(tester, find.text('Salvar alterações'));
        await waitFor(
          tester,
          find.text(
            income
                ? 'Receita atualizada com sucesso.'
                : 'Despesa atualizada com sucesso.',
          ),
        );
        await waitFor(tester, find.text(savedDescription));
        expect((await current()).record.id, id);
        expect((await current()).record.amount, '0.20');
        final beforeMove = await expenses.financialSummary(
          year: 2026,
          month: 10,
        );
        await editItem(tester, savedDescription);
        await tester.enterText(find.byType(TextFormField).at(1), '0,40');
        await tester.enterText(find.byType(TextFormField).at(2), '15/11/2026');
        await press(tester, find.text('Salvar alterações'));
        await waitFor(
          tester,
          find.text(
            income
                ? 'Receita atualizada com sucesso.'
                : 'Despesa atualizada com sucesso.',
          ),
        );
        await tester.pumpAndSettle();
        expect(find.text(savedDescription), findsNothing);
        expect(find.text('Outubro de 2026'), findsOneWidget);
        expect(
          tester
              .widget<TextFormField>(find.byKey(const ValueKey('startDate')))
              .controller!
              .text,
          '15/10/2026',
        );
        expect(
          tester
              .widget<TextFormField>(find.byKey(const ValueKey('endDate')))
              .controller!
              .text,
          '15/10/2026',
        );
        final afterMove = await expenses.financialSummary(
          year: 2026,
          month: 10,
        );
        final beforeTotal = income
            ? beforeMove.incomeTotal
            : beforeMove.expenseTotal;
        final afterTotal = income
            ? afterMove.incomeTotal
            : afterMove.expenseTotal;
        expect(cents(beforeTotal) - cents(afterTotal), BigInt.from(20));
        final finalState = await current();
        expect(finalState.record.amount, '0.40');
        debugPrint(
          'LIVE_EDIT_PASS type=${income ? 'income' : 'expense'} id=$id tag=${finalState.etag} amount=0.40 moved=2026-11-15 cancel=no-write conflict=412',
        );
        await tester.pumpWidget(const SizedBox.shrink());
        await tester.pumpAndSettle();
      },
    );
  }
}

BigInt cents(String decimal) => BigInt.parse(decimal.replaceAll('.', ''));
Future<void> waitFor(WidgetTester tester, Finder finder) async {
  for (var attempt = 0; attempt < 150; attempt++) {
    if (finder.evaluate().isNotEmpty) return;
    await tester.pump(const Duration(milliseconds: 200));
  }
  expect(finder, findsWidgets);
}

Future<void> press(WidgetTester tester, Finder finder) async {
  FocusManager.instance.primaryFocus?.unfocus();
  await tester.pumpAndSettle();
  await Scrollable.ensureVisible(tester.element(finder), alignment: 0.5);
  await tester.pump(const Duration(milliseconds: 300));
  await tester.tap(finder);
  await tester.pumpAndSettle();
}

Future<void> editItem(WidgetTester tester, String description) async {
  final card = find.ancestor(
    of: find.text(description),
    matching: find.byType(Card),
  );
  await press(tester, find.descendant(of: card, matching: find.text('Editar')));
  await waitFor(tester, find.text(description));
  expect(
    find.byType(IncomeForm).evaluate().isNotEmpty ||
        find.byType(ExpenseForm).evaluate().isNotEmpty,
    isTrue,
  );
}
