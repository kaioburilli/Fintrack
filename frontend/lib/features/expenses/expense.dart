const categories = {
  'ALIMENTACAO': 'Alimentação',
  'TRANSPORTE': 'Transporte',
  'MORADIA': 'Moradia',
  'SAUDE': 'Saúde',
  'EDUCACAO': 'Educação',
  'LAZER': 'Lazer',
  'OUTROS': 'Outros',
};

String trimDescription(String value) => value.replaceAll(
  RegExp(
    r'^[\u0009-\u000D\u0020\u0085\u00A0\u1680\u2000-\u200A\u2028\u2029\u202F\u205F\u3000]+|[\u0009-\u000D\u0020\u0085\u00A0\u1680\u2000-\u200A\u2028\u2029\u202F\u205F\u3000]+$',
  ),
  '',
);

String? descriptionError(String value) {
  final text = trimDescription(value);
  if (text.isEmpty) return 'Informe a descrição.';
  if (text.contains('\u0000')) {
    return 'A descrição contém um caractere inválido.';
  }
  if (text.runes.length > 120) return 'Use no máximo 120 caracteres.';
  return null;
}

int parseCents(String value) {
  if (!RegExp(r'^(0|[1-9][0-9]{0,8})([.,][0-9]{1,2})?$').hasMatch(value) ||
      value.contains('\n')) {
    throw const FormatException('Informe um valor como 35,90, sem milhares.');
  }
  final parts = value.replaceAll(',', '.').split('.');
  final cents =
      int.parse(parts.first) * 100 +
      int.parse(parts.length == 1 ? '00' : parts[1].padRight(2, '0'));
  if (cents < 1 || cents > 99999999999) {
    throw const FormatException(
      'Valor permitido: R\$ 0,01 a R\$ 999999999,99.',
    );
  }
  return cents;
}

String decimalAmount(int cents) =>
    '${cents ~/ 100}.${(cents % 100).toString().padLeft(2, '0')}';

String civilDate(String value) {
  if (!RegExp(r'^[0-9]{2}/[0-9]{2}/[0-9]{4}$').hasMatch(value) ||
      value.length != 10) {
    throw const FormatException('Informe a data em DD/MM/AAAA.');
  }
  final parts = value.split('/').map(int.parse).toList();
  final date = DateTime.utc(parts[2], parts[1], parts[0]);
  if (parts[2] < 1 ||
      date.year != parts[2] ||
      date.month != parts[1] ||
      date.day != parts[0]) {
    throw const FormatException('Informe uma data válida.');
  }
  return '${value.substring(6)}-${value.substring(3, 5)}-${value.substring(0, 2)}';
}

class Expense {
  final String id, description, category, amount, expenseDate;
  Expense.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      description = json['description'] as String,
      category = json['category'] as String,
      amount = json['amount'] as String,
      expenseDate = json['expenseDate'] as String {
    if (!RegExp(r'^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$').hasMatch(id) ||
        descriptionError(description) != null ||
        !categories.containsKey(category) ||
        json['currency'] != 'BRL' ||
        decimalAmount(parseCents(amount)) != amount ||
        expenseDate.length != 10 ||
        !RegExp(r'^[0-9]{4}-[0-9]{2}-[0-9]{2}$').hasMatch(expenseDate)) {
      throw const FormatException('Resposta inválida da API.');
    }
    civilDate(displayDate);
  }
  String get displayAmount => 'R\$ ${amount.replaceAll('.', ',')}';
  String get displayDate =>
      '${expenseDate.substring(8)}/${expenseDate.substring(5, 7)}/${expenseDate.substring(0, 4)}';
}
