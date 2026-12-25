import 'dart:async';
import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:fintrack/features/expenses/expense.dart';
import 'package:fintrack/features/expenses/expenses_api.dart';

const item = {
  'id': '00000000-0000-4000-8000-000000000001',
  'description': 'Café',
  'category': 'OUTROS',
  'amount': '0.10',
  'currency': 'BRL',
  'expenseDate': '2026-12-19',
};
void main() {
  test('filtered GET uses exact civil query and preserves envelope', () async {
    final api = ExpensesApi(
      baseUrl: 'http://example.invalid:8080',
      client: MockClient((request) async {
        expect(
          request.url.toString(),
          'http://example.invalid:8080/api/v1/expenses?startDate=0001-01-01&endDate=9999-12-31',
        );
        return jsonResponse(
          jsonEncode({
            'items': [item],
          }),
          200,
        );
      }),
    );
    expect(
      (await api.list(
        startDate: '0001-01-01',
        endDate: '9999-12-31',
      )).single.amount,
      '0.10',
    );
  });
  test('invalid client period never sends an unfiltered fallback', () async {
    var requests = 0;
    final api = ExpensesApi(
      baseUrl: 'http://localhost',
      client: MockClient((_) async {
        requests++;
        return jsonResponse('{"items":[]}', 200);
      }),
    );
    for (final pair in <(String?, String?)>[
      ('2026-11-01', null),
      (null, '2026-11-30'),
      ('', ''),
      ('2026-11-30', '2026-11-01'),
      ('2026-02-29', '2026-11-30'),
      ('0000-01-01', '2026-11-30'),
      ('2026-1-01', '2026-11-30'),
      ('2026-11-01', '2026-11-30T00:00:00Z'),
    ]) {
      await expectLater(
        api.list(startDate: pair.$1, endDate: pair.$2),
        throwsA(isA<ApiFailure>()),
      );
    }
    expect(requests, 0);
  });
  for (final response in [
    jsonResponse('{}', 400),
    jsonResponse('{}', 500),
    jsonResponse('{}', 503),
    jsonResponse('bad', 200),
    jsonResponse('{}', 200),
  ]) {
    test(
      'filtered GET failure ${response.statusCode} ${response.body} stays failure',
      () async {
        final api = ExpensesApi(
          baseUrl: 'http://localhost',
          client: MockClient((_) async => response),
        );
        await expectLater(
          api.list(startDate: '2026-11-01', endDate: '2026-11-30'),
          throwsA(isA<ApiFailure>()),
        );
      },
    );
  }
  test('filtered GET timeout and disconnection stay failures', () async {
    for (final disconnected in [false, true]) {
      final pending = Completer<http.Response>();
      final api = ExpensesApi(
        baseUrl: 'http://localhost',
        timeout: const Duration(milliseconds: 1),
        client: MockClient((_) {
          if (disconnected) throw http.ClientException('Disconnected');
          return pending.future;
        }),
      );
      await expectLater(
        api.list(startDate: '2026-11-01', endDate: '2026-11-30'),
        throwsA(isA<ApiFailure>()),
      );
      if (!disconnected) pending.complete(jsonResponse('{"items":[]}', 200));
    }
  });
  test('exact monetary conversion including boundaries', () {
    for (final value in ['35,90', '35.9', '35.90']) {
      expect(decimalAmount(parseCents(value)), '35.90');
    }
    expect(parseCents('999999999,99'), 99999999999);
    expect(parseCents('0,01'), 1);
    expect(decimalAmount(parseCents('0,10') + parseCents('0,20')), '0.30');
    for (final value in [
      '0',
      '-1',
      '1.230',
      '1.234,56',
      '1e2',
      '01.00',
      '1000000000',
      '35,90\n',
    ]) {
      expect(() => parseCents(value), throwsFormatException);
    }
  });
  test('unicode description and calendar validation', () {
    expect(descriptionError('😀' * 120), isNull);
    expect(descriptionError('😀' * 121), isNotNull);
    expect(descriptionError('\u00A0'), isNotNull);
    expect(trimDescription('\u0085A  B\u3000'), 'A  B');
    expect(civilDate('29/02/2024'), '2024-02-29');
    for (final value in [
      '29/02/2026',
      '31/04/2026',
      '01/01/0000',
      '2026-12-19',
    ]) {
      expect(() => civilDate(value), throwsFormatException);
    }
  });
  test('GET configured URL and UTF8', () async {
    final api = ExpensesApi(
      baseUrl: 'http://example.invalid:8080',
      client: MockClient((request) async {
        expect(
          request.url.toString(),
          'http://example.invalid:8080/api/v1/expenses',
        );
        expect(request.method, 'GET');
        return http.Response.bytes(
          utf8.encode(
            jsonEncode({
              'items': [item],
            }),
          ),
          200,
        );
      }),
    );
    expect((await api.list()).single.description, 'Café');
  });
  test('POST sends string fields and requires 201', () async {
    final input = {
      'description': 'Café',
      'category': 'OUTROS',
      'amount': '0.10',
      'expenseDate': '2026-12-19',
    };
    final api = ExpensesApi(
      baseUrl: 'http://localhost:8080',
      client: MockClient((request) async {
        expect(request.method, 'POST');
        expect(jsonDecode(request.body), input);
        return jsonResponse(jsonEncode(item), 201);
      }),
    );
    expect((await api.create(input)).amount, '0.10');
  });
  test('422 exposes field errors', () async {
    final api = ExpensesApi(
      baseUrl: 'http://localhost',
      client: MockClient(
        (_) async => jsonResponse(
          '{"errors":[{"field":"amount","message":"Valor inválido."}]}',
          422,
        ),
      ),
    );
    await expectLater(
      api.create({}),
      throwsA(
        isA<ApiFailure>()
            .having((e) => e.fields['amount'], 'field', 'Valor inválido.')
            .having((e) => e.uncertain, 'uncertain', false),
      ),
    );
  });
  test('timeout never retries after late completion', () async {
    var calls = 0;
    final pending = Completer<http.Response>();
    final api = ExpensesApi(
      baseUrl: 'http://localhost',
      timeout: const Duration(milliseconds: 1),
      client: MockClient((_) {
        calls++;
        return pending.future;
      }),
    );
    await expectLater(
      api.create({}),
      throwsA(isA<ApiFailure>().having((e) => e.uncertain, 'uncertain', true)),
    );
    pending.complete(jsonResponse(jsonEncode(item), 201));
    await Future<void>.delayed(const Duration(milliseconds: 5));
    expect(calls, 1);
  });
  for (final response in [
    jsonResponse('{}', 503),
    jsonResponse('bad', 201),
    jsonResponse(jsonEncode(item), 200),
    jsonResponse(jsonEncode({...item, 'amount': 0.1}), 201),
  ]) {
    test(
      'failed or unexpected POST ${response.statusCode} ${response.body}',
      () async {
        final api = ExpensesApi(
          baseUrl: 'http://localhost',
          client: MockClient((_) async => response),
        );
        await expectLater(
          api.create({}),
          throwsA(
            isA<ApiFailure>().having((e) => e.uncertain, 'uncertain', true),
          ),
        );
      },
    );
  }
  test('list failure is never empty', () async {
    final api = ExpensesApi(
      baseUrl: 'http://localhost',
      client: MockClient((_) async => jsonResponse('{}', 503)),
    );
    await expectLater(api.list(), throwsA(isA<ApiFailure>()));
  });

  group('monthly summary API', () {
    const response = {
      'year': 2026,
      'month': 12,
      'totalAmount': '100.00',
      'currency': 'BRL',
    };
    final failure = throwsA(
      isA<ApiFailure>()
          .having((error) => error.message, 'message', contains('resumo'))
          .having((error) => error.uncertain, 'uncertain', false),
    );

    test('queries the exact month and preserves decimal strings at all sizes', () async {
      for (final (year, month, total) in [
        (2026, 12, '100.00'),
        (1, 1, '0.00'),
        (9999, 12, '1999999999.98'),
        (999, 9, '0.30'),
        (2099, 2, '90071992547409.93'),
        (2026, 1, '123456789012345678901234567890.01'),
      ]) {
        final api = ExpensesApi(
          baseUrl: 'http://example.invalid:8080',
          client: MockClient((request) async {
            expect(request.method, 'GET');
            expect(
              request.url.toString(),
              'http://example.invalid:8080/api/v1/expenses/summary?year=${year.toString().padLeft(4, '0')}&month=$month',
            );
            expect(
              request.headers['accept'],
              'application/json, application/problem+json',
            );
            expect(request.body, isEmpty);
            return jsonResponse(
              jsonEncode({
                'year': year,
                'month': month,
                'totalAmount': total,
                'currency': 'BRL',
              }),
              200,
            );
          }),
        );
        final summary = await api.summary(year: year, month: month);
        expect(summary.year, year);
        expect(summary.month, month);
        expect(summary.currency, 'BRL');
        expect(summary.totalAmount, total);
        expect(summary.displayAmount, 'R\$ ${total.replaceAll('.', ',')}');
      }
    });

    test('rejects out-of-range local parameters without a request', () async {
      var requests = 0;
      final api = ExpensesApi(
        baseUrl: 'http://localhost',
        client: MockClient((_) async {
          requests++;
          return jsonResponse(jsonEncode(response), 200);
        }),
      );
      for (final (year, month) in [
        (0, 12),
        (-1, 1),
        (10000, 1),
        (2026, 0),
        (2026, 13),
        (2026, -1),
      ]) {
        await expectLater(api.summary(year: year, month: month), failure);
      }
      expect(requests, 0);
    });

    for (final status in [400, 406, 500, 503, 201, 204]) {
      test(
        'HTTP $status is a summary failure even with a success-shaped body',
        () async {
          final api = ExpensesApi(
            baseUrl: 'http://localhost',
            client: MockClient(
              (_) async => jsonResponse(jsonEncode(response), status),
            ),
          );
          await expectLater(api.summary(year: 2026, month: 12), failure);
        },
      );
    }

    test(
      'invalid response shapes, periods and currencies are failures',
      () async {
        final malformed = <Object>[
          [],
          {},
          for (final field in response.keys) {...response}..remove(field),
          {...response, 'extra': true},
          {...response, 'year': 2025},
          {...response, 'year': '2026'},
          {...response, 'year': 2026.5},
          {...response, 'month': 11},
          {...response, 'month': '12'},
          {...response, 'month': 13},
          {...response, 'currency': 'USD'},
          {...response, 'currency': null},
        ];
        for (final value in malformed) {
          final api = ExpensesApi(
            baseUrl: 'http://localhost',
            client: MockClient(
              (_) async => jsonResponse(jsonEncode(value), 200),
            ),
          );
          await expectLater(api.summary(year: 2026, month: 12), failure);
        }
        final api = ExpensesApi(
          baseUrl: 'http://localhost',
          client: MockClient((_) async => jsonResponse('not JSON', 200)),
        );
        await expectLater(api.summary(year: 2026, month: 12), failure);
      },
    );

    test(
      'total must be a canonical non-negative decimal string with two places',
      () async {
        for (final total in <Object?>[
          null,
          0,
          100.0,
          true,
          '',
          '0',
          '00.00',
          '-1.00',
          '+1.00',
          '100.0',
          '1.001',
          '1,00',
          '1e2',
          ' 1.00',
          '1.00 ',
          '1.00\n',
          '１.00',
          '1,000.00',
        ]) {
          final api = ExpensesApi(
            baseUrl: 'http://localhost',
            client: MockClient(
              (_) async => jsonResponse(
                jsonEncode({...response, 'totalAmount': total}),
                200,
              ),
            ),
          );
          await expectLater(api.summary(year: 2026, month: 12), failure);
        }
      },
    );

    test(
      'timeout and disconnection do not return zero or repeat the GET',
      () async {
        for (final disconnected in [false, true]) {
          var requests = 0;
          final pending = Completer<http.Response>();
          final api = ExpensesApi(
            baseUrl: 'http://localhost',
            timeout: const Duration(milliseconds: 1),
            client: MockClient((_) {
              requests++;
              if (disconnected) throw http.ClientException('Disconnected');
              return pending.future;
            }),
          );
          await expectLater(api.summary(year: 2026, month: 12), failure);
          if (!disconnected) {
            pending.complete(jsonResponse(jsonEncode(response), 200));
            await Future<void>.delayed(const Duration(milliseconds: 5));
          }
          expect(requests, 1);
        }
      },
    );
  });
}

http.Response jsonResponse(String body, int status) => http.Response.bytes(
  utf8.encode(body),
  status,
  headers: {'content-type': 'application/json; charset=utf-8'},
);
