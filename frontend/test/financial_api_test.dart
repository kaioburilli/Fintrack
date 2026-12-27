import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/testing.dart';
import 'package:fintrack/features/expenses/expenses_api.dart';
import 'package:fintrack/features/expenses/financial_summary.dart';

import 'expenses_api_test.dart' show jsonResponse;

Map<String, dynamic> result({
  String income = '100.00',
  String expense = '35.90',
  String balance = '64.10',
}) => {
  'year': 2026,
  'month': 12,
  'incomeTotal': income,
  'expenseTotal': expense,
  'balance': balance,
  'currency': 'BRL',
};

void main() {
  test(
    'financial URI and exact positive zero negative and long results',
    () async {
      for (final value in [
        result(),
        result(income: '0.30', expense: '0.00', balance: '0.30'),
        result(income: '50.00', expense: '100.00', balance: '-50.00'),
        result(income: '100.00', expense: '100.00', balance: '0.00'),
        result(
          income: '90071992547409.93',
          expense: '0.10',
          balance: '90071992547409.83',
        ),
      ]) {
        final api = ExpensesApi(
          baseUrl: 'http://localhost:8080',
          client: MockClient((request) async {
            expect(request.url.path, '/api/v1/financial-summary');
            expect(request.url.queryParameters, {
              'year': '2026',
              'month': '12',
            });
            return jsonResponse(jsonEncode(value), 200);
          }),
        );
        final summary = await api.financialSummary(year: 2026, month: 12);
        expect(summary.balance, value['balance']);
        expect(
          FinancialSummary.display(summary.balance),
          'R\$ ${summary.balance.replaceAll('.', ',')}',
        );
      }
    },
  );

  test(
    'malformed totals and inconsistent responses are recoverable failures',
    () async {
      for (final value in [
        {...result(), 'balance': '-0.00'},
        {...result(), 'balance': '64.11'},
        {...result(), 'incomeTotal': '-100.00'},
        {...result(), 'incomeTotal': 100},
        {...result(), 'balance': '+64.10'},
        {...result(), 'balance': '064.10'},
        {...result(), 'balance': '64.1'},
        {...result(), 'balance': '64.10\n'},
        {...result(), 'year': 2025},
        {...result(), 'month': 11},
        {...result(), 'currency': 'USD'},
        {...result(), 'extra': true},
        <String, dynamic>{},
      ]) {
        final api = ExpensesApi(
          baseUrl: 'http://localhost',
          client: MockClient((_) async => jsonResponse(jsonEncode(value), 200)),
        );
        await expectLater(
          api.financialSummary(year: 2026, month: 12),
          throwsA(isA<ApiFailure>()),
        );
      }
    },
  );

  test(
    'invalid request periods never send and GET failures are not successes',
    () async {
      var calls = 0;
      final api = ExpensesApi(
        baseUrl: 'http://localhost',
        client: MockClient((_) async {
          calls++;
          return jsonResponse(jsonEncode(result()), 503);
        }),
      );
      for (final (year, month) in [
        (0, 12),
        (10000, 1),
        (2026, 0),
        (2026, 13),
      ]) {
        await expectLater(
          api.financialSummary(year: year, month: month),
          throwsA(isA<ApiFailure>()),
        );
      }
      expect(calls, 0);
      await expectLater(
        api.financialSummary(year: 2026, month: 12),
        throwsA(
          isA<ApiFailure>().having(
            (e) => e.uncertain,
            'GET certain failure',
            false,
          ),
        ),
      );
    },
  );
}
