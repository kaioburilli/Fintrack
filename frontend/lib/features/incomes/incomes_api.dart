import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'income.dart';
import '../expenses/expenses_api.dart' show ApiFailure;
import '../expenses/expense.dart' show civilDate;
import '../expenses/entry_editing_api.dart';

enum _IncomeOperation { list, create }

class IncomesApi {
  final http.Client client;
  final Uri endpoint;
  final Duration timeout;
  IncomesApi({
    required this.client,
    required String baseUrl,
    this.timeout = const Duration(seconds: 15),
  }) : endpoint = Uri.parse(baseUrl).resolve('/api/v1/incomes');

  Future<List<Income>> list({String? startDate, String? endDate}) async {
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
    final data = await _request(_IncomeOperation.list, uri);
    try {
      if (data.length != 1) throw const FormatException();
      return (data['items'] as List)
          .map((item) => Income.fromJson(item as Map<String, dynamic>))
          .toList();
    } catch (_) {
      throw const ApiFailure('Não foi possível interpretar a listagem.');
    }
  }

  Future<Income> create(Map<String, String> input) async {
    final data = await _request(_IncomeOperation.create, endpoint, input);
    try {
      return Income.fromJson(data);
    } catch (_) {
      throw const ApiFailure(
        'Resposta inesperada. Atualize o histórico antes de enviar novamente.',
        uncertain: true,
      );
    }
  }

  Future<({Income record, String etag})> getById(String id) async {
    final result = await loadRecordForEditing(client, endpoint, id, timeout);
    try {
      return (record: Income.fromJson(result.data), etag: result.etag);
    } catch (_) {
      throw const ApiFailure(
        'Não foi possível interpretar o lançamento atual.',
      );
    }
  }

  Future<Income> update(
    String id,
    Map<String, String> input,
    String etag,
  ) async {
    final data = await updateRecord(client, endpoint, id, input, etag, timeout);
    try {
      return Income.fromJson(data);
    } catch (_) {
      throw const ApiFailure(
        'Edição não confirmada. Consulte a versão atual antes de salvar novamente.',
        uncertain: true,
      );
    }
  }

  Future<Map<String, dynamic>> _request(
    _IncomeOperation operation,
    Uri uri, [
    Map<String, String>? input,
  ]) async {
    final post = operation == _IncomeOperation.create;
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
          _IncomeOperation.create =>
            uncertain
                ? 'Cadastro não confirmado. Atualize o histórico antes de enviar novamente.'
                : 'Cadastro rejeitado. Confira os campos e tente novamente.',
          _IncomeOperation.list =>
            response.statusCode == 400
                ? 'Filtro inválido. Confira as datas inicial e final.'
                : 'Não foi possível carregar as receitas.',
        };
        throw ApiFailure(message, fields: fields, uncertain: uncertain);
      }
      return json;
    } on ApiFailure {
      rethrow;
    } catch (_) {
      final message = switch (operation) {
        _IncomeOperation.create => 'Cadastro não confirmado. Atualize o histórico antes de enviar novamente.',
        _IncomeOperation.list => 'Não foi possível carregar as receitas. Verifique a conexão e tente novamente.',
      };
      throw ApiFailure(message, uncertain: post);
    }
  }
}
