import 'dart:async';
import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:fintrack/features/expenses/expenses_api.dart';
import 'package:fintrack/features/incomes/incomes_api.dart';

const recordId = '00000000-0000-4000-8000-000000000001';
Map<String, dynamic> record(bool income) => {
  'id': recordId,
  'description': 'Atual',
  'category': income ? 'SALARIO' : 'ALIMENTACAO',
  'amount': '0.10',
  'currency': 'BRL',
  income ? 'receivedDate' : 'expenseDate': '2026-12-19',
};
String tag(bool income, [int version = 0]) =>
    '"${income ? 'income' : 'expense'}-$recordId-v$version-r1"';
http.Response response(Object body, int status, {String? etag}) =>
    http.Response(
      jsonEncode(body),
      status,
      headers: {
        'content-type': 'application/json; charset=utf-8',
        'ETag': ?etag,
      },
    );
dynamic api(
  bool income,
  Future<http.Response> Function(http.Request) handler, {
  Duration timeout = const Duration(seconds: 1),
}) {
  final client = MockClient(handler);
  return income
      ? IncomesApi(
          client: client,
          baseUrl: 'http://localhost:8080',
          timeout: timeout,
        )
      : ExpensesApi(
          client: client,
          baseUrl: 'http://localhost:8080',
          timeout: timeout,
        );
}

void main() {
  for (final income in [false, true]) {
    group(income ? 'income editing' : 'expense editing', () {
      test('GET returns fresh record with quoted opaque ETag', () async {
        final service = api(income, (request) async {
          expect(request.method, 'GET');
          expect(
            request.url.path,
            '/api/v1/${income ? 'incomes' : 'expenses'}/$recordId',
          );
          expect(request.url.query, '');
          expect(
            request.headers['Accept'],
            contains('application/problem+json'),
          );
          return response(record(income), 200, etag: tag(income));
        });
        final current = await service.getById(recordId);
        expect(current.record.description, 'Atual');
        expect(current.etag, tag(income));
      });

      test(
        'PUT sends four strings and exact If-Match, accepts 200 without ETag',
        () async {
          final input = record(income)
            ..remove('id')
            ..remove('currency');
          final service = api(income, (request) async {
            expect(request.method, 'PUT');
            expect(request.headers['If-Match'], tag(income));
            expect(jsonDecode(request.body), input);
            return response(record(income), 200);
          });
          final saved = await service.update(
            recordId,
            Map<String, String>.from(input),
            tag(income),
          );
          expect(saved.id, recordId);
          expect(saved.amount, '0.10');
        },
      );

      for (final invalid in [
        null,
        'W/"old"',
        'old',
        '"unknown"',
        tag(!income),
        '${tag(income)}\n',
      ]) {
        test('GET rejects unusable ETag $invalid', () async {
          final service = api(
            income,
            (_) async => response(record(income), 200, etag: invalid),
          );
          await expectLater(
            service.getById(recordId),
            throwsA(
              isA<ApiFailure>().having((e) => e.uncertain, 'uncertain', false),
            ),
          );
        });
      }

      for (final change in [
        {'id': '00000000-0000-4000-8000-000000000002'},
        {'amount': '0.100'},
        {'category': income ? 'ALIMENTACAO' : 'SALARIO'},
        {'description': ' não normalizada '},
        {'currency': 'USD'},
        {'version': 1},
        {income ? 'receivedDate' : 'expenseDate': '2026-02-30'},
      ]) {
        test(
          'invalid success record $change blocks GET and makes PUT uncertain',
          () async {
            var requests = 0;
            final service = api(income, (_) async {
              requests++;
              return response(
                {...record(income), ...change},
                200,
                etag: tag(income),
              );
            });
            await expectLater(
              service.getById(recordId),
              throwsA(isA<ApiFailure>()),
            );
            await expectLater(
              service.update(recordId, <String, String>{}, tag(income)),
              throwsA(
                isA<ApiFailure>().having((e) => e.uncertain, 'uncertain', true),
              ),
            );
            expect(requests, 2);
          },
        );
      }

      for (final status in [400, 404, 406, 412, 415, 422, 428, 500, 503]) {
        test('classifies $status without retrying PUT', () async {
          var writes = 0;
          final service = api(income, (_) async {
            writes++;
            return response({
              'errors': status == 422
                  ? [
                      {
                        'field': 'amount',
                        'code': 'AMOUNT_OUT_OF_RANGE',
                        'message': 'Valor inválido.',
                      },
                    ]
                  : [],
            }, status);
          });
          await expectLater(
            service.update(recordId, <String, String>{}, tag(income)),
            throwsA(
              isA<ApiFailure>()
                  .having((e) => e.status, 'status', status)
                  .having((e) => e.uncertain, 'uncertain', status >= 500)
                  .having(
                    (e) => e.fields,
                    'fields',
                    status == 422
                        ? {'amount': 'Valor inválido.'}
                        : <String, String>{},
                  ),
            ),
          );
          expect(writes, 1);
        });
      }

      test('network failure and timeout never retry a write', () async {
        for (final timeout in [false, true]) {
          var writes = 0;
          final pending = Completer<http.Response>();
          final service = api(income, (_) async {
            writes++;
            if (timeout) return pending.future;
            throw http.ClientException('lost');
          }, timeout: const Duration(milliseconds: 5));
          await expectLater(
            service.update(recordId, <String, String>{}, tag(income)),
            throwsA(
              isA<ApiFailure>().having((e) => e.uncertain, 'uncertain', true),
            ),
          );
          expect(writes, 1);
          if (timeout) pending.complete(response(record(income), 200));
        }
      });

      test('malformed JSON and non-JSON 200 cannot confirm PUT', () async {
        for (final value in [
          http.Response(
            '{',
            200,
            headers: {'content-type': 'application/json'},
          ),
          http.Response(
            jsonEncode(record(income)),
            200,
            headers: {'content-type': 'text/plain'},
          ),
        ]) {
          final service = api(income, (_) async => value);
          await expectLater(
            service.update(recordId, <String, String>{}, tag(income)),
            throwsA(
              isA<ApiFailure>().having((e) => e.uncertain, 'uncertain', true),
            ),
          );
        }
      });
    });
  }
}
