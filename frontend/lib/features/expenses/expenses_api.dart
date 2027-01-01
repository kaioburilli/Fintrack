import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'expense.dart';
import 'expense_summary.dart';
import 'financial_summary.dart';
import 'entry_editing_api.dart';

enum _ExpenseOperation { list, summary, create }

class ApiFailure implements Exception {
  final String message;
  final Map<String, String> fields;
  final bool uncertain;
  final int? status;
  const ApiFailure(
    this.message, {
    this.fields = const {},
    this.uncertain = false,
    this.status,
  });
}

class ExpensesApi {
  final http.Client client;
  final Uri endpoint;
  final Duration timeout;
  ExpensesApi({
    required this.client,
    required String baseUrl,
    this.timeout = const Duration(seconds: 15),
  }) : endpoint = Uri.parse(baseUrl).resolve('/api/v1/expenses');

  Future<List<Expense>> list({String? startDate, String? endDate}) async {
    if (startDate != null || endDate != null) {
      try {
        for (final value in [startDate, endDate]) {
          if (value == null ||
              value.length != 10 ||
              !RegExp(r'^[0-9]{4}-[0-9]{2}-[0-9]{2}$').hasMatch(value)) {
            throw const FormatException();
          }
          civilDate(
            '${value.substring(8)}/${value.substring(5, 7)}/${value.substring(0, 4)}',
          );
        }
        if (startDate!.compareTo(endDate!) > 0) throw const FormatException();
      } on FormatException {
        throw const ApiFailure(
          'Filtro inválido. Confira as datas inicial e final.',
        );
      }
    }
    final uri = startDate == null
        ? endpoint
        : endpoint.replace(
            queryParameters: {'startDate': startDate, 'endDate': endDate!},
          );
    final data = await _request(_ExpenseOperation.list, uri);
    try {
      return (data['items'] as List)
          .map((item) => Expense.fromJson(item as Map<String, dynamic>))
          .toList();
    } catch (_) {
      throw const ApiFailure('Não foi possível interpretar a listagem.');
    }
  }

  Future<ExpenseSummary> summary({
    required int year,
    required int month,
  }) async {
    if (year < 1 || year > 9999 || month < 1 || month > 12) {
      throw const ApiFailure(
        'Período do resumo inválido. Confira o mês e o ano.',
      );
    }
    final uri = endpoint.replace(
      path: '${endpoint.path}/summary',
      queryParameters: {
        'year': year.toString().padLeft(4, '0'),
        'month': '$month',
      },
    );
    final data = await _request(_ExpenseOperation.summary, uri);
    try {
      final summary = ExpenseSummary.fromJson(data);
      if (summary.year != year || summary.month != month) {
        throw const FormatException(
          'Período do resumo diferente do solicitado.',
        );
      }
      return summary;
    } catch (_) {
      throw const ApiFailure('Não foi possível interpretar o resumo mensal.');
    }
  }

  Future<Expense> create(Map<String, String> input) async {
    final data = await _request(_ExpenseOperation.create, endpoint, input);
    try {
      return Expense.fromJson(data);
    } catch (_) {
      throw const ApiFailure(
        'Resposta inesperada. Atualize o histórico antes de enviar novamente.',
        uncertain: true,
      );
    }
  }

  Future<({Expense record, String etag})> getById(String id) async {
    final result = await loadRecordForEditing(client, endpoint, id, timeout);
    try {
      final record = Expense.fromJson(result.data);
      if (trimDescription(record.description) != record.description) {
        throw const FormatException();
      }
      return (record: record, etag: result.etag);
    } catch (_) {
      throw const ApiFailure(
        'Não foi possível interpretar o lançamento atual.',
      );
    }
  }

  Future<Expense> update(
    String id,
    Map<String, String> input,
    String etag,
  ) async {
    final data = await updateRecord(client, endpoint, id, input, etag, timeout);
    try {
      final record = Expense.fromJson(data);
      if (trimDescription(record.description) != record.description) {
        throw const FormatException();
      }
      return record;
    } catch (_) {
      throw const ApiFailure(
        'Edição não confirmada. Consulte a versão atual antes de salvar novamente.',
        uncertain: true,
      );
    }
  }

  Future<FinancialSummary> financialSummary({
    required int year,
    required int month,
  }) async {
    if (year < 1 || year > 9999 || month < 1 || month > 12) {
      throw const ApiFailure(
        'Período do resumo inválido. Confira o mês e o ano.',
      );
    }
    final uri = endpoint.replace(
      path: '/api/v1/financial-summary',
      queryParameters: {
        'year': year.toString().padLeft(4, '0'),
        'month': '$month',
      },
    );
    final data = await _request(_ExpenseOperation.summary, uri);
    try {
      final summary = FinancialSummary.fromJson(data);
      if (summary.year != year || summary.month != month) {
        throw const FormatException();
      }
      return summary;
    } catch (_) {
      throw const ApiFailure('Não foi possível interpretar o resumo mensal.');
    }
  }

  Future<Map<String, dynamic>> _request(
    _ExpenseOperation operation,
    Uri uri, [
    Map<String, String>? input,
  ]) async {
    final post = operation == _ExpenseOperation.create;
    try {
      const headers = {
        'Accept': 'application/json, application/problem+json',
        'Content-Type': 'application/json; charset=utf-8',
      };
      final response =
          await (post
                  ? client.post(uri, headers: headers, body: jsonEncode(input))
                  : client.get(uri, headers: headers))
              .timeout(timeout);
      final json =
          jsonDecode(utf8.decode(response.bodyBytes)) as Map<String, dynamic>;
      if (response.statusCode != (post ? 201 : 200)) {
        final fields = <String, String>{};
        if (response.statusCode == 422 && json['errors'] is List) {
          for (final error in json['errors'] as List) {
            fields[error['field'] as String] = error['message'] as String;
          }
        }
        final uncertain =
            post && ![400, 406, 415, 422].contains(response.statusCode);
        final message = switch (operation) {
          _ExpenseOperation.create =>
            uncertain
                ? 'Cadastro não confirmado. Atualize o histórico antes de enviar novamente.'
                : 'Cadastro rejeitado. Confira os campos e tente novamente.',
          _ExpenseOperation.list =>
            response.statusCode == 400
                ? 'Filtro inválido. Confira as datas inicial e final.'
                : 'Não foi possível carregar as despesas.',
          _ExpenseOperation.summary =>
            response.statusCode == 400
                ? 'Período do resumo inválido. Confira o mês e o ano.'
                : 'Não foi possível carregar o resumo mensal.',
        };
        throw ApiFailure(message, fields: fields, uncertain: uncertain);
      }
      return json;
    } on ApiFailure {
      rethrow;
    } catch (_) {
      final message = switch (operation) {
        _ExpenseOperation.create => 'Cadastro não confirmado. Atualize o histórico antes de enviar novamente.',
        _ExpenseOperation.list => 'Não foi possível carregar as despesas. Verifique a conexão e tente novamente.',
        _ExpenseOperation.summary => 'Não foi possível carregar o resumo mensal. Verifique a conexão e tente novamente.',
      };
      throw ApiFailure(message, uncertain: post);
    }
  }
}
