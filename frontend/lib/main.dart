import 'package:flutter/material.dart';

import 'features/expenses/expenses_api.dart';
import 'features/expenses/expenses_page.dart';

void main() {
  runApp(const FinTrackApp());
}

class FinTrackApp extends StatelessWidget {
  const FinTrackApp({super.key, this.api, this.now});
  final ExpensesApi? api;
  final DateTime Function()? now;

  @override
  Widget build(BuildContext context) {
    const brandColor = Color(0xFF176B5B);

    return MaterialApp(
      title: 'FinTrack',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: brandColor),
        scaffoldBackgroundColor: const Color(0xFFF5F8F6),
        useMaterial3: true,
      ),
      home: ExpensesPage(api: api, now: now),
    );
  }
}
