class ExpenseSummary {
  final int year, month;
  final String totalAmount, currency;

  ExpenseSummary.fromJson(Map<String, dynamic> json)
    : year = json['year'] as int,
      month = json['month'] as int,
      totalAmount = json['totalAmount'] as String,
      currency = json['currency'] as String {
    if (json.length != 4 ||
        year < 1 ||
        year > 9999 ||
        month < 1 ||
        month > 12 ||
        currency != 'BRL' ||
        RegExp(r'^(0|[1-9][0-9]*)\.[0-9]{2}$').stringMatch(totalAmount) !=
            totalAmount) {
      throw const FormatException('Resposta inválida do resumo mensal.');
    }
  }

  String get displayAmount => 'R\$ ${totalAmount.replaceAll('.', ',')}';
}
