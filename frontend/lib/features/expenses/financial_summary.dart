class FinancialSummary {
  final int year, month;
  final String incomeTotal, expenseTotal, balance;

  FinancialSummary.fromJson(Map<String, dynamic> json)
    : year = json['year'] as int,
      month = json['month'] as int,
      incomeTotal = json['incomeTotal'] as String,
      expenseTotal = json['expenseTotal'] as String,
      balance = json['balance'] as String {
    final total = RegExp(r'^(0|[1-9][0-9]*)\.[0-9]{2}$');
    final result = RegExp(r'^-?(0|[1-9][0-9]*)\.[0-9]{2}$');
    if (json.length != 6 ||
        year < 1 ||
        year > 9999 ||
        month < 1 ||
        month > 12 ||
        json['currency'] != 'BRL' ||
        total.stringMatch(incomeTotal) != incomeTotal ||
        total.stringMatch(expenseTotal) != expenseTotal ||
        result.stringMatch(balance) != balance ||
        balance == '-0.00' ||
        _cents(incomeTotal) - _cents(expenseTotal) != _cents(balance)) {
      throw const FormatException('Resposta inválida do resumo financeiro.');
    }
  }

  static BigInt _cents(String value) => BigInt.parse(value.replaceAll('.', ''));
  static String display(String value) => 'R\$ ${value.replaceAll('.', ',')}';
  String get displayAmount => display(expenseTotal);
  String get resultLabel => balance == '0.00'
      ? 'Resultado zero'
      : balance.startsWith('-')
      ? 'Resultado negativo'
      : 'Resultado positivo';
}
