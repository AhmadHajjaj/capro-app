import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:provider/provider.dart';

import 'core/theme.dart';
import 'screens/lock_screen.dart';
import 'screens/shell.dart';
import 'state/settings.dart';

class CaproApp extends StatelessWidget {
  const CaproApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'CAPro',
      debugShowCheckedModeBanner: false,
      theme: buildTheme(),
      locale: const Locale('ar'),
      supportedLocales: const [Locale('ar'), Locale('en')],
      localizationsDelegates: const [
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      home: const LockGate(child: Shell()),
    );
  }
}

// القفل عند الرجوع للتطبيق بعد غياب
class LockGate extends StatefulWidget {
  const LockGate({super.key, required this.child});

  final Widget child;

  @override
  State<LockGate> createState() => _LockGateState();
}

class _LockGateState extends State<LockGate> {
  // الكاميرا والملفات تخرج من التطبيق مؤقتاً، فلا نقفل إلا بعد غياب فعلي
  static const _grace = Duration(seconds: 45);

  late final AppLifecycleListener _life;
  late bool _locked = context.read<Settings>().lock;
  DateTime? _leftAt;

  @override
  void initState() {
    super.initState();
    _life = AppLifecycleListener(
      onPause: () => _leftAt = DateTime.now(),
      onResume: () {
        final left = _leftAt;
        _leftAt = null;
        if (left == null || !context.read<Settings>().lock) return;
        if (DateTime.now().difference(left) > _grace) setState(() => _locked = true);
      },
    );
  }

  @override
  void dispose() {
    _life.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    if (_locked) return LockScreen(onUnlocked: () => setState(() => _locked = false));
    return widget.child;
  }
}
