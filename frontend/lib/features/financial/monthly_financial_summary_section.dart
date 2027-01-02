import 'package:flutter/material.dart';

import '../expenses/financial_summary.dart';

/// Shared monthly presentation; the page owns state, form key and controller.
class MonthlyFinancialSummarySection extends StatelessWidget {
  const MonthlyFinancialSummarySection({
    super.key,
    required this.period,
    required this.selectedMonth,
    required this.yearController,
    required this.formKey,
    required this.summary,
    required this.loading,
    required this.error,
    required this.validateYear,
    required this.onMonthChanged,
    required this.onApply,
    required this.onRefresh,
  });

  final ({int year, int month}) period;
  final int selectedMonth;
  final TextEditingController yearController;
  final GlobalKey<FormState> formKey;
  final FinancialSummary? summary;
  final bool loading;
  final String? error;
  final FormFieldValidator<String> validateYear;
  final ValueChanged<int> onMonthChanged;
  final VoidCallback onApply, onRefresh;

  static const _months = [
    'Janeiro',
    'Fevereiro',
    'Março',
    'Abril',
    'Maio',
    'Junho',
    'Julho',
    'Agosto',
    'Setembro',
    'Outubro',
    'Novembro',
    'Dezembro',
  ];

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Card(
      margin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Form(
          key: formKey,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Text(
                      'Resumo financeiro mensal',
                      style: theme.textTheme.titleMedium,
                    ),
                  ),
                  IconButton(
                    onPressed: onRefresh,
                    tooltip: 'Atualizar resumo',
                    icon: const Icon(Icons.refresh),
                  ),
                ],
              ),
              Text(
                '${_months[period.month - 1]} de ${period.year.toString().padLeft(4, '0')}',
                key: const ValueKey('summaryPeriod'),
                style: theme.textTheme.bodyLarge,
              ),
              if (loading)
                const Padding(
                  padding: EdgeInsets.symmetric(vertical: 8),
                  child: Row(
                    children: [
                      SizedBox(
                        width: 20,
                        height: 20,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      ),
                      SizedBox(width: 12),
                      Flexible(child: Text('Carregando resumo mensal…')),
                    ],
                  ),
                )
              else if (error != null) ...[
                Text(error!, style: TextStyle(color: theme.colorScheme.error)),
                Align(
                  alignment: Alignment.centerLeft,
                  child: TextButton(
                    key: const ValueKey('retrySummary'),
                    onPressed: onRefresh,
                    child: const Text(
                      'Tentar novamente',
                      semanticsLabel: 'Tentar novamente o resumo mensal',
                    ),
                  ),
                ),
              ] else if (summary != null) ...[
                const Text('Entradas do mês'),
                Text(
                  FinancialSummary.display(summary!.incomeTotal),
                  key: const ValueKey('incomeTotal'),
                ),
                const Text('Saídas do mês'),
                Text(
                  summary!.displayAmount,
                  key: const ValueKey('summaryTotal'),
                  semanticsLabel:
                      'Total de despesas: ${summary!.displayAmount}',
                  style: theme.textTheme.headlineSmall,
                ),
                const Text('Resultado do mês'),
                Text(
                  '${summary!.resultLabel}: ${FinancialSummary.display(summary!.balance)}',
                  key: const ValueKey('financialResult'),
                  style: theme.textTheme.titleLarge,
                ),
              ],
              const SizedBox(height: 12),
              Wrap(
                spacing: 12,
                runSpacing: 8,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  SizedBox(
                    width: 150,
                    child: DropdownButtonFormField<int>(
                      key: const ValueKey('summaryMonth'),
                      initialValue: selectedMonth,
                      isExpanded: true,
                      decoration: const InputDecoration(labelText: 'Mês'),
                      items: [
                        for (var index = 0; index < _months.length; index++)
                          DropdownMenuItem(
                            value: index + 1,
                            child: Text(_months[index]),
                          ),
                      ],
                      onChanged: (value) {
                        if (value != null) onMonthChanged(value);
                      },
                    ),
                  ),
                  SizedBox(
                    width: 96,
                    child: TextFormField(
                      key: const ValueKey('summaryYear'),
                      controller: yearController,
                      keyboardType: TextInputType.number,
                      decoration: const InputDecoration(
                        labelText: 'Ano',
                        hintText: 'AAAA',
                        errorMaxLines: 3,
                      ),
                      validator: validateYear,
                      onFieldSubmitted: (_) => onApply(),
                    ),
                  ),
                  FilledButton(
                    onPressed: onApply,
                    child: const Text('Consultar resumo'),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
