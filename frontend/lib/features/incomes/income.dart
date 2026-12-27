import '../expenses/expense.dart';

const incomeCategories = {
  'SALARIO': 'Salário',
  'FREELANCE': 'Freelance',
  'RENDIMENTOS': 'Rendimentos',
  'REEMBOLSO': 'Reembolso',
  'VENDAS': 'Vendas',
  'PRESENTE': 'Presente',
  'OUTROS': 'Outros',
};

class Income {
  final String id, description, category, amount, receivedDate;
  Income.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      description = json['description'] as String,
      category = json['category'] as String,
      amount = json['amount'] as String,
      receivedDate = json['receivedDate'] as String {
    if (json.length != 6 ||
        RegExp(r'^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$')
                .stringMatch(id) !=
            id ||
        descriptionError(description) != null ||
        trimDescription(description) != description ||
        !incomeCategories.containsKey(category) ||
        json['currency'] != 'BRL' ||
        decimalAmount(parseCents(amount)) != amount ||
        receivedDate.length != 10 ||
        RegExp(r'^[0-9]{4}-[0-9]{2}-[0-9]{2}$').stringMatch(receivedDate) !=
            receivedDate) {
      throw const FormatException('Resposta inválida da API.');
    }
    civilDate(displayDate);
  }
  String get displayAmount => 'R\$ ${amount.replaceAll('.', ',')}';
  String get displayDate =>
      '${receivedDate.substring(8)}/${receivedDate.substring(5, 7)}/${receivedDate.substring(0, 4)}';
}
