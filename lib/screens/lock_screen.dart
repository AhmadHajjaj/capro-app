import 'package:flutter/material.dart';

import '../core/theme.dart';
import '../services/lock.dart';
import '../widgets/logo.dart';

class LockScreen extends StatefulWidget {
  const LockScreen({super.key, required this.onUnlocked});

  final VoidCallback onUnlocked;

  @override
  State<LockScreen> createState() => _LockScreenState();
}

class _LockScreenState extends State<LockScreen> {
  bool _trying = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _unlock());
  }

  Future<void> _unlock() async {
    if (_trying) return;
    setState(() => _trying = true);
    final ok = await AppLock.unlock();
    if (!mounted) return;
    setState(() => _trying = false);
    if (ok) widget.onUnlocked();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const CaproMark(size: 96),
            const SizedBox(height: 20),
            const CaproWordmark(size: 30),
            const SizedBox(height: 8),
            const Text('مستنداتك مقفلة', style: TextStyle(color: Brand.muted)),
            const SizedBox(height: 32),
            FilledButton.icon(
              onPressed: _trying ? null : _unlock,
              icon: const Icon(Icons.fingerprint),
              label: const Text('فتح'),
            ),
          ],
        ),
      ),
    );
  }
}
