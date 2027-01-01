import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;

import 'income.dart';
import '../expenses/expense.dart';
import '../expenses/expenses_api.dart' show ApiFailure;

import 'incomes_api.dart';

class IncomePanel extends StatefulWidget {
  final IncomesApi? api;
  final VoidCallback? onCreated;
  const IncomePanel({super.key, this.api, this.onCreated});
  @override
  State<IncomePanel> createState() => _IncomePanelState();
}

class _IncomePanelState extends State<IncomePanel> {
  http.Client? _ownedClient;
  late final IncomesApi _api;
  List<Income>? _items;
  bool _loading = true;
  String? _error, _success;
  int _generation = 0;
  final _filterForm = GlobalKey<FormState>();
  final _startDate = TextEditingController(),
      _endDate = TextEditingController();
  ({String start, String end})? _period;

  @override
  void initState() {
    super.initState();
    _api =
        widget.api ??
        IncomesApi(
          client: _ownedClient = http.Client(),
          baseUrl: const String.fromEnvironment(
            'API_BASE_URL',
            defaultValue: 'http://localhost:8080',
          ),
        );
    _load();
  }

  Future<bool> _load({bool completeHistory = false}) async {
    final generation = ++_generation;
    final period = completeHistory ? null : _period;
    setState(() {
      _loading = true;
      _error = null;
      _items = null;
    });
    try {
      final items = await _api.list(
        startDate: period?.start,
        endDate: period?.end,
      );
      if (!mounted || generation != _generation) return false;
      setState(() {
        _items = items;
        if (completeHistory) _resetFilter();
      });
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

  String? _validateDate(String? value, String label) {
    if (value == null || value.isEmpty) return 'Informe a data $label.';
    try {
      civilDate(value);
      return null;
    } on FormatException {
      return 'Informe uma data válida em DD/MM/AAAA.';
    }
  }

  String? _validateEnd(String? value) {
    final error = _validateDate(value, 'final');
    if (error != null) return error;
    try {
      if (civilDate(_startDate.text).compareTo(civilDate(value!)) > 0) {
        return 'A data inicial deve ser menor ou igual à data final.';
      }
    } on FormatException {
      // The initial field reports its own error.
    }
    return null;
  }

  void _applyFilter() {
    if (!_filterForm.currentState!.validate()) return;
    _period = (
      start: civilDate(_startDate.text),
      end: civilDate(_endDate.text),
    );
    _load();
  }

  void _resetFilter() {
    _filterForm.currentState?.reset();
    _startDate.clear();
    _endDate.clear();
    _period = null;
  }

  void _clearFilter() {
    _resetFilter();
    _load();
  }

  String _displayDate(String value) =>
      '${value.substring(8)}/${value.substring(5, 7)}/${value.substring(0, 4)}';

  Future<void> _newIncome() async {
    setState(() => _success = null);
    final created = await Navigator.of(context).push<bool>(
      MaterialPageRoute(
        builder: (_) =>
            IncomeForm(api: _api, refresh: () => _load(completeHistory: true)),
      ),
    );
    if (!mounted || created != true) return;
    setState(() => _success = 'Receita cadastrada com sucesso.');
    widget.onCreated?.call();
    await _load();
  }

  Future<void> _editIncome(Income item) async {
    setState(() => _success = null);
    final updated = await Navigator.of(context).push<bool>(
      MaterialPageRoute(
        builder: (_) =>
            IncomeForm(api: _api, recordId: item.id, refresh: () => _load()),
      ),
    );
    if (!mounted || updated != true) return;
    setState(() => _success = 'Receita atualizada com sucesso.');
    widget.onCreated?.call();
    await _load();
  }

  @override
  void dispose() {
    _ownedClient?.close();
    _startDate.dispose();
    _endDate.dispose();

    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    children: [
      Align(
        alignment: Alignment.centerRight,
        child: IconButton(
          onPressed: _loading ? null : _load,
          tooltip: 'Atualizar receitas',
          icon: const Icon(Icons.refresh),
        ),
      ),

      FilledButton.icon(
        onPressed: _newIncome,
        icon: const Icon(Icons.add),
        label: const Text('Nova receita'),
      ),
      if (_success != null)
        Padding(
          padding: const EdgeInsets.only(top: 16),
          child: Text(_success!, semanticsLabel: _success),
        ),
      const SizedBox(height: 16),
      const SizedBox(height: 16),
      Form(
        key: _filterForm,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            TextFormField(
              key: const ValueKey('startDate'),
              controller: _startDate,
              keyboardType: TextInputType.datetime,
              decoration: const InputDecoration(
                labelText: 'Data inicial',
                hintText: 'DD/MM/AAAA',
                errorMaxLines: 3,
              ),
              validator: (value) => _validateDate(value, 'inicial'),
            ),
            TextFormField(
              key: const ValueKey('endDate'),
              controller: _endDate,
              keyboardType: TextInputType.datetime,
              decoration: const InputDecoration(
                labelText: 'Data final',
                hintText: 'DD/MM/AAAA',
                errorMaxLines: 3,
              ),
              validator: _validateEnd,
            ),
            const SizedBox(height: 16),
            Wrap(
              spacing: 12,
              runSpacing: 8,
              children: [
                FilledButton(
                  onPressed: _applyFilter,
                  child: const Text('Filtrar'),
                ),
                TextButton(
                  onPressed: _clearFilter,
                  child: const Text('Limpar filtro'),
                ),
              ],
            ),
            const SizedBox(height: 16),
            Text(
              _period == null
                  ? 'Todas as receitas'
                  : 'Período aplicado: ${_displayDate(_period!.start)} a ${_displayDate(_period!.end)}',
            ),
          ],
        ),
      ),
      if (_loading)
        const Padding(
          padding: EdgeInsets.all(24),
          child: Center(
            child: Column(
              children: [
                CircularProgressIndicator(),
                SizedBox(height: 12),
                Text('Carregando receitas…'),
              ],
            ),
          ),
        ),
      if (_error != null) ...[
        Text(
          '${_success == null
              ? ''
              : _success!.contains('atualizada')
              ? 'Edição confirmada, mas a atualização da lista falhou. '
              : 'Cadastro confirmado, mas a atualização da lista falhou. '}${_error!}${_items != null ? ' Histórico não atualizado.' : ''}',
        ),
        TextButton(
          key: const ValueKey('retryIncomes'),
          onPressed: _load,
          child: const Text(
            'Tentar novamente',
            semanticsLabel: 'Tentar novamente a listagem',
          ),
        ),
      ],
      if (!_loading && _error == null && _items?.isEmpty == true)
        Padding(
          padding: const EdgeInsets.all(24),
          child: Text(
            _period == null
                ? 'Nenhuma receita cadastrada'
                : 'Nenhuma receita no período selecionado',
          ),
        ),
      for (final item in _items ?? <Income>[])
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
                  '${incomeCategories[item.category]} • ${item.displayDate}',
                ),
                Text(
                  item.displayAmount,
                  style: Theme.of(context).textTheme.titleLarge,
                ),
                TextButton(
                  onPressed: () => _editIncome(item),
                  child: Text(
                    'Editar',
                    semanticsLabel: 'Editar receita ${item.description}',
                  ),
                ),
              ],
            ),
          ),
        ),
    ],
  );
}

class IncomeForm extends StatefulWidget {
  final IncomesApi api;
  final Future<bool> Function() refresh;
  final String? recordId;
  const IncomeForm({
    super.key,
    required this.api,
    required this.refresh,
    this.recordId,
  });
  @override
  State<IncomeForm> createState() => _IncomeFormState();
}

class _IncomeFormState extends State<IncomeForm> {
  final _form = GlobalKey<FormState>();
  final _description = TextEditingController(),
      _amount = TextEditingController(),
      _date = TextEditingController();
  String? _category, _message;
  Map<String, String> _errors = {};
  bool _saving = false, _uncertain = false;
  bool _loading = false, _blocked = false, _notFound = false;
  String? _etag;
  int _loadGeneration = 0, _loadedRevision = 0;
  bool get _editing => widget.recordId != null;
  bool get _enabled => !_saving && !_loading && (!_editing || _etag != null);

  @override
  void initState() {
    super.initState();
    if (_editing) _loadCurrent();
  }

  @override
  void didUpdateWidget(covariant IncomeForm oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.recordId != widget.recordId) {
      _loadGeneration++;
      _saving = false;
      _etag = null;
      _blocked = false;
      _notFound = false;
      _uncertain = false;
      _description.clear();
      _amount.clear();
      _date.clear();
      _category = null;
      if (_editing) _loadCurrent();
    }
  }

  Future<void> _loadCurrent() async {
    final generation = ++_loadGeneration;
    final wasUncertain = _uncertain;
    setState(() {
      _loading = true;
      _message = null;
    });
    try {
      final current = await widget.api.getById(widget.recordId!);
      if (!mounted || generation != _loadGeneration) return;
      setState(() {
        _form.currentState?.reset();
        _description.text = current.record.description;
        _category = current.record.category;
        _amount.text = current.record.amount.replaceAll('.', ',');
        _date.text = current.record.displayDate;
        _etag = current.etag;
        _loadedRevision++;
        _blocked = false;
        _notFound = false;
        _uncertain = false;
        _errors = {};
        _message = wasUncertain
            ? 'Versão atual carregada. A consulta não confirma a tentativa anterior. Revise os dados antes de salvar.'
            : null;
      });
    } on ApiFailure catch (error) {
      if (mounted && generation == _loadGeneration) {
        setState(() {
          _message = error.message;
          _notFound = error.status == 404;
        });
      }
    } finally {
      if (mounted && generation == _loadGeneration) {
        setState(() => _loading = false);
      }
    }
  }

  Future<void> _reloadCurrent() async {
    if (_saving || _loading) return;
    if (_etag != null) {
      final replace = await showDialog<bool>(
        context: context,
        builder: (context) => AlertDialog(
          title: const Text('Substituir rascunho?'),
          content: const Text(
            'Carregar a versão atual substituirá os dados digitados pelos dados do servidor. A consulta não confirma uma tentativa anterior de edição.',
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context, false),
              child: const Text('Manter rascunho'),
            ),
            FilledButton(
              onPressed: () => Navigator.pop(context, true),
              child: const Text('Carregar versão atual'),
            ),
          ],
        ),
      );
      if (!mounted || replace != true) return;
    }
    await _loadCurrent();
  }

  String? _validate(String field, String value) {
    if (_errors.containsKey(field)) return _errors[field];
    try {
      if (field == 'description') return descriptionError(value);
      if (field == 'amount') parseCents(value);
      if (field == 'receivedDate') civilDate(value);
      return null;
    } on FormatException catch (error) {
      return error.message;
    }
  }

  Future<void> _save() async {
    if (_saving ||
        _uncertain ||
        _loading ||
        _blocked ||
        _notFound ||
        (_editing && _etag == null)) {
      return;
    }
    setState(() {
      _errors = {};
      _message = null;
      _uncertain = false;
    });
    if (!_form.currentState!.validate()) return;
    final generation = _loadGeneration;
    setState(() => _saving = true);
    try {
      final input = <String, String>{
        'description': trimDescription(_description.text),
        'category': _category!,
        'amount': decimalAmount(parseCents(_amount.text)),
        'receivedDate': civilDate(_date.text),
      };
      if (_editing) {
        await widget.api.update(widget.recordId!, input, _etag!);
      } else {
        await widget.api.create(input);
      }
      if (mounted && generation == _loadGeneration) {
        Navigator.pop(context, true);
      }
    } on ApiFailure catch (error) {
      if (mounted && generation == _loadGeneration) {
        setState(() {
          _errors = Map.of(error.fields);
          _message = error.message;
          _uncertain = error.uncertain;
          _blocked = _editing && [412, 428].contains(error.status);
          _notFound = _editing && error.status == 404;
        });
        _form.currentState!.validate();
      }
    } finally {
      if (mounted && generation == _loadGeneration) {
        setState(() => _saving = false);
      }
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
      appBar: AppBar(title: Text(_editing ? 'Editar receita' : 'Nova receita')),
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
                  if (_loading) const Text('Carregando lançamento…'),
                  TextFormField(
                    controller: _description,
                    enabled: _enabled,
                    decoration: const InputDecoration(labelText: 'Descrição'),
                    validator: (value) => _validate('description', value ?? ''),
                    onChanged: (_) => _errors.remove('description'),
                  ),
                  DropdownButtonFormField<String>(
                    key: ValueKey(_loadedRevision),
                    initialValue: _category,
                    decoration: const InputDecoration(labelText: 'Categoria'),
                    items: incomeCategories.entries
                        .map(
                          (entry) => DropdownMenuItem(
                            value: entry.key,
                            child: Text(entry.value),
                          ),
                        )
                        .toList(),
                    onChanged: !_enabled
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
                    enabled: _enabled,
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
                    enabled: _enabled,
                    keyboardType: TextInputType.datetime,
                    decoration: const InputDecoration(
                      labelText: 'Data de recebimento (DD/MM/AAAA)',
                      helperText: 'Datas futuras são verificadas pelo servidor em São Paulo.',
                    ),
                    validator: (value) =>
                        _validate('receivedDate', value ?? ''),
                    onChanged: (_) => _errors.remove('receivedDate'),
                  ),
                  const SizedBox(height: 24),
                  if (_message != null) Text(_message!),
                  if (_uncertain && !_editing)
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
                  if (_editing &&
                      !_notFound &&
                      (_etag == null || _blocked || _uncertain))
                    TextButton(
                      onPressed: _saving || _loading ? null : _reloadCurrent,
                      child: Text(
                        _etag == null
                            ? 'Tentar novamente'
                            : 'Carregar versão atual',
                      ),
                    ),
                  if (_editing && _uncertain)
                    const Text(
                      'Cancelar não reverte uma possível gravação já enviada.',
                    ),
                  FilledButton(
                    onPressed: !_enabled || _uncertain || _blocked || _notFound
                        ? null
                        : _save,
                    child: Text(
                      _saving
                          ? 'Salvando…'
                          : _editing
                          ? 'Salvar alterações'
                          : 'Salvar receita',
                    ),
                  ),
                  TextButton(
                    onPressed: _saving
                        ? null
                        : () => Navigator.pop(context, false),
                    child: const Text('Cancelar'),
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
