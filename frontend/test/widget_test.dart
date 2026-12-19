import 'package:flutter_test/flutter_test.dart';

import 'package:fintrack/main.dart';

void main() {
  testWidgets('shows the FinTrack development screen', (tester) async {
    await tester.pumpWidget(const FinTrackApp());

    expect(find.text('FinTrack'), findsOneWidget);
    expect(find.text('Controle suas despesas em um só lugar.'), findsOneWidget);
    expect(find.text('Aplicação em desenvolvimento'), findsOneWidget);
  });
}
