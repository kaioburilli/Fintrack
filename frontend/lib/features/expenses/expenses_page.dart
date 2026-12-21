import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;

import 'expense.dart';
import 'expenses_api.dart';

class ExpensesPage extends StatefulWidget {
  final ExpensesApi? api;
  const ExpensesPage({super.key, this.api});
  @override
  State<ExpensesPage> createState() => _ExpensesPageState();
}

class _ExpensesPageState extends State<ExpensesPage> {
  http.Client? _ownedClient;
  late final ExpensesApi _api;
  List<Expense>? _items;
  bool _loading = true;
  String? _error, _success;
  int _generation = 0;

  @override
  void initState() {
    super.initState();
    _api =
        widget.api ??
        ExpensesApi(
          client: _ownedClient = http.Client(),
          baseUrl: const String.fromEnvironment(
            'API_BASE_URL',
            defaultValue: 'http://localhost:8080',
          ),
        );
    _load();
  }

  Future<bool> _load() async {
    final generation = ++_generation;
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final items = await _api.list();
      if (mounted && generation == _generation) setState(() => _items = items);
      return true;
    } on ApiFailure catch (error) {
      if (mounted && generation == _generation) {
        setState(() => _error = error.message);
      }
      return false;
    } finally {
      if (mounted && generation == _generation) {
        setState(() => _loading = false);
      }
    }
  }

  Future<void> _newExpense() async {
    setState(() => _success = null);
    final created = await Navigator.of(context).push<bool>(
      MaterialPageRoute(
        builder: (_) => ExpenseForm(api: _api, refresh: _load),
      ),
    );
    if (!mounted || created != true) return;
    setState(() => _success = 'Despesa cadastrada com sucesso.');
    await _load();
  }

  @override
  void dispose() {
    _ownedClient?.close();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(
      title: const Text('FinTrack'),
      actions: [
        IconButton(
          onPressed: _loading ? null : _load,
          tooltip: 'Atualizar despesas',
          icon: const Icon(Icons.refresh),
        ),
      ],
    ),
    body: Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 760),
        child: ListView(
          padding: const EdgeInsets.all(24),
          children: [
            FilledButton.icon(
              onPressed: _newExpense,
              icon: const Icon(Icons.add),
              label: const Text('Nova despesa'),
            ),
            if (_success != null)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 16),
                child: Text(_success!, semanticsLabel: _success),
              ),
            if (_loading)
              const Padding(
                padding: EdgeInsets.all(24),
                child: Center(child: CircularProgressIndicator()),
              ),
            if (_error != null) ...[
              Text(
                '${_success != null ? 'Cadastro confirmado, mas a atualização da lista falhou. ' : ''}${_error!}${_items != null ? ' Histórico não atualizado.' : ''}',
              ),
              TextButton(
                onPressed: _load,
                child: const Text('Tentar novamente'),
              ),
            ],
            if (!_loading && _error == null && _items?.isEmpty == true)
              const Padding(
                padding: EdgeInsets.all(24),
                child: Text('Nenhuma despesa cadastrada'),
              ),
            for (final item in _items ?? <Expense>[])
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        item.description,
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      Text(
                        '${categories[item.category]} • ${item.displayDate}',
                      ),
                      Text(
                        item.displayAmount,
                        style: Theme.of(context).textTheme.titleLarge,
                      ),
                    ],
                  ),
                ),
              ),
          ],
        ),
      ),
    ),
  );
}

class ExpenseForm extends StatefulWidget {
  final ExpensesApi api;
  final Future<bool> Function() refresh;
  const ExpenseForm({super.key, required this.api, required this.refresh});
  @override
  State<ExpenseForm> createState() => _ExpenseFormState();
}

class _ExpenseFormState extends State<ExpenseForm> {
  final _form = GlobalKey<FormState>();
  final _description = TextEditingController(),
      _amount = TextEditingController(),
      _date = TextEditingController();
  String? _category, _message;
  Map<String, String> _errors = {};
  bool _saving = false, _uncertain = false;

  String? _validate(String field, String value) {
    if (_errors.containsKey(field)) return _errors[field];
    try {
      if (field == 'description') return descriptionError(value);
      if (field == 'amount') parseCents(value);
      if (field == 'expenseDate') civilDate(value);
      return null;
    } on FormatException catch (error) {
      return error.message;
    }
  }

  Future<void> _save() async {
    if (_saving) return;
    setState(() {
      _errors = {};
      _message = null;
      _uncertain = false;
    });
    if (!_form.currentState!.validate()) return;
    setState(() => _saving = true);
    try {
      await widget.api.create({
        'description': trimDescription(_description.text),
        'category': _category!,
        'amount': decimalAmount(parseCents(_amount.text)),
        'expenseDate': civilDate(_date.text),
      });
      if (mounted) Navigator.pop(context, true);
    } on ApiFailure catch (error) {
      if (mounted) {
        setState(() {
          _errors = error.fields;
          _message = error.message;
          _uncertain = error.uncertain;
        });
        _form.currentState!.validate();
      }
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  @override
  void dispose() {
    _description.dispose();
    _amount.dispose();
    _date.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => PopScope(
    canPop: !_saving,
    child: Scaffold(
      appBar: AppBar(title: const Text('Nova despesa')),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 600),
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: Form(
              key: _form,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  TextFormField(
                    controller: _description,
                    enabled: !_saving,
                    decoration: const InputDecoration(labelText: 'Descrição'),
                    validator: (value) => _validate('description', value ?? ''),
                    onChanged: (_) => _errors.remove('description'),
                  ),
                  DropdownButtonFormField<String>(
                    initialValue: _category,
                    decoration: const InputDecoration(labelText: 'Categoria'),
                    items: categories.entries
                        .map(
                          (entry) => DropdownMenuItem(
                            value: entry.key,
                            child: Text(entry.value),
                          ),
                        )
                        .toList(),
                    onChanged: _saving
                        ? null
                        : (value) {
                            setState(() {
                              _category = value;
                              _errors.remove('category');
                            });
                          },
                    validator: (value) =>
                        _errors['category'] ??
                        (value == null ? 'Selecione uma categoria.' : null),
                  ),
                  TextFormField(
                    controller: _amount,
                    enabled: !_saving,
                    keyboardType: const TextInputType.numberWithOptions(
                      decimal: true,
                    ),
                    decoration: const InputDecoration(
                      labelText: 'Valor (R\$)',
                      hintText: '35,90',
                    ),
                    validator: (value) => _validate('amount', value ?? ''),
                    onChanged: (_) => _errors.remove('amount'),
                  ),
                  TextFormField(
                    controller: _date,
                    enabled: !_saving,
                    keyboardType: TextInputType.datetime,
                    decoration: const InputDecoration(
                      labelText: 'Data (DD/MM/AAAA)',
                      helperText: 'Datas futuras são verificadas pelo servidor em São Paulo.',
                    ),
                    validator: (value) => _validate('expenseDate', value ?? ''),
                    onChanged: (_) => _errors.remove('expenseDate'),
                  ),
                  const SizedBox(height: 24),
                  if (_message != null) Text(_message!),
                  if (_uncertain)
                    TextButton(
                      onPressed: _saving
                          ? null
                          : () async {
                              final refreshed = await widget.refresh();
                              if (!context.mounted) return;
                              if (refreshed) {
                                Navigator.pop(context, false);
                              } else {
                                setState(
                                  () => _message = 'Não foi possível consultar o histórico. Os campos foram preservados; tente consultar novamente antes de reenviar.',
                                );
                              }
                            },
                      child: const Text(
                        'Consultar histórico antes de reenviar',
                      ),
                    ),
                  FilledButton(
                    onPressed: _saving ? null : _save,
                    child: Text(_saving ? 'Salvando…' : 'Salvar despesa'),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    ),
  );
}
