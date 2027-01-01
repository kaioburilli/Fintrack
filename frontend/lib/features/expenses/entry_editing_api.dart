import 'dart:convert';

import 'package:http/http.dart' as http;

import 'expenses_api.dart' show ApiFailure;

const _headers = {
  'Accept': 'application/json, application/problem+json',
  'Content-Type': 'application/json; charset=utf-8',
};

Future<({Map<String, dynamic> data, String etag})> loadRecordForEditing(
  http.Client client,
  Uri endpoint,
  String id,
  Duration timeout,
) async {
  try {
    final response = await client
        .get(_recordUri(endpoint, id), headers: _headers)
        .timeout(timeout);
    final data = _read(response, writing: false);
    final etag = _header(response, 'etag');
    final type = endpoint.path.endsWith('/expenses') ? 'expense' : 'income';
    if (etag == null ||
        RegExp('^"$type-$id-v(0|[1-9][0-9]*)-r1"\$').stringMatch(etag) !=
            etag ||
        data['id'] != id ||
        data.length != 6) {
      throw const FormatException();
    }
    return (data: data, etag: etag);
  } on ApiFailure {
    rethrow;
  } catch (_) {
    throw const ApiFailure(
      'Não foi possível carregar o lançamento atual. Tente novamente.',
    );
  }
}

Future<Map<String, dynamic>> updateRecord(
  http.Client client,
  Uri endpoint,
  String id,
  Map<String, String> input,
  String etag,
  Duration timeout,
) async {
  try {
    final response = await client
        .put(
          _recordUri(endpoint, id),
          headers: {..._headers, 'If-Match': etag},
          body: jsonEncode(input),
        )
        .timeout(timeout);
    final data = _read(response, writing: true);
    if (data['id'] != id || data.length != 6) {
      throw const FormatException();
    }
    return data;
  } on ApiFailure {
    rethrow;
  } catch (_) {
    throw const ApiFailure(
      'Edição não confirmada. Consulte a versão atual antes de salvar novamente.',
      uncertain: true,
    );
  }
}

Uri _recordUri(Uri endpoint, String id) {
  if (RegExp(r'^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$').stringMatch(id) !=
      id) {
    throw const ApiFailure('Identificador de lançamento inválido.');
  }
  return endpoint.replace(path: '${endpoint.path}/$id');
}

Map<String, dynamic> _read(http.Response response, {required bool writing}) {
  if (response.statusCode != 200) {
    final status = response.statusCode;
    final uncertain =
        writing && ![400, 404, 406, 412, 415, 422, 428].contains(status);
    final fields = <String, String>{};
    if (status == 422) {
      try {
        final body = jsonDecode(utf8.decode(response.bodyBytes));
        for (final error in body['errors'] as List) {
          fields[error['field'] as String] = error['message'] as String;
        }
      } catch (_) {
        // The rejection is known; a malformed field list must not enable retry of an uncertain write.
      }
    }
    final message = switch (status) {
      404 => 'O lançamento solicitado não foi encontrado.',
      412 => 'O lançamento foi alterado por outro cliente. Carregue a versão atual antes de salvar novamente.',
      428 => 'Consulte a versão atual antes de salvar novamente.',
      _ =>
        uncertain
            ? 'Edição não confirmada. Consulte a versão atual antes de salvar novamente.'
            : writing
            ? 'Edição rejeitada. Confira os campos e tente novamente.'
            : 'Não foi possível carregar o lançamento atual. Tente novamente.',
    };
    throw ApiFailure(
      message,
      fields: fields,
      uncertain: uncertain,
      status: status,
    );
  }
  if (_header(
        response,
        'content-type',
      )?.split(';').first.trim().toLowerCase() !=
      'application/json') {
    throw const FormatException();
  }
  return jsonDecode(utf8.decode(response.bodyBytes)) as Map<String, dynamic>;
}

String? _header(http.Response response, String name) {
  for (final entry in response.headers.entries) {
    if (entry.key.toLowerCase() == name) return entry.value;
  }
  return null;
}
