import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'expense.dart';

class ApiFailure implements Exception {
  final String message;
  final Map<String, String> fields;
  final bool uncertain;
  const ApiFailure(
    this.message, {
    this.fields = const {},
    this.uncertain = false,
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
    final data = await _request(false, null, uri);
    try {
      return (data['items'] as List)
          .map((item) => Expense.fromJson(item as Map<String, dynamic>))
          .toList();
    } catch (_) {
      throw const ApiFailure('Não foi possível interpretar a listagem.');
    }
  }

  Future<Expense> create(Map<String, String> input) async {
    final data = await _request(true, input);
    try {
      return Expense.fromJson(data);
    } catch (_) {
      throw const ApiFailure(
        'Resposta inesperada. Atualize o histórico antes de enviar novamente.',
        uncertain: true,
      );
    }
  }

  Future<Map<String, dynamic>> _request(
    bool post, [
    Map<String, String>? input,
    Uri? uri,
  ]) async {
    try {
      const headers = {
        'Accept': 'application/json, application/problem+json',
        'Content-Type': 'application/json; charset=utf-8',
      };
      final response =
          await (post
                  ? client.post(
                      endpoint,
                      headers: headers,
                      body: jsonEncode(input),
                    )
                  : client.get(uri ?? endpoint, headers: headers))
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
        throw ApiFailure(
          uncertain
              ? 'Cadastro não confirmado. Atualize o histórico antes de enviar novamente.'
              : (post
                    ? 'Cadastro rejeitado. Confira os campos e tente novamente.'
                    : (response.statusCode == 400
                          ? 'Filtro inválido. Confira as datas inicial e final.'
                          : 'Não foi possível carregar as despesas.')),
          fields: fields,
          uncertain: uncertain,
        );
      }
      return json;
    } on ApiFailure {
      rethrow;
    } catch (_) {
      throw ApiFailure(
        post
            ? 'Cadastro não confirmado. Atualize o histórico antes de enviar novamente.'
            : 'Não foi possível carregar as despesas. Verifique a conexão e tente novamente.',
        uncertain: post,
      );
    }
  }
}
