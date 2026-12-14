import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/theme.dart';
import '../models/scan_page.dart';
import '../services/lock.dart';
import '../state/settings.dart';
import '../widgets/busy.dart';
import '../widgets/logo.dart';

// الإعدادات
class SettingsScreen extends StatelessWidget {
  const SettingsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<Settings>();

    return Scaffold(
      appBar: AppBar(title: const Text('الإعدادات')),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 680),
          child: ListView(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 32),
            children: [
              const _Label('الخصوصية'),
              Card(
                child: SwitchListTile(
                  value: settings.lock,
                  title: const Text('قفل التطبيق'),
                  subtitle: const Text('بصمة الوجه أو الإصبع', style: TextStyle(color: Brand.muted)),
                  secondary: const Icon(Icons.lock_outline, color: Brand.gold),
                  onChanged: (on) async {
                    if (on) {
                      if (!await AppLock.supported()) {
                        if (context.mounted) toast(context, 'جهازك ما يدعم القفل');
                        return;
                      }
                      // نتأكد قبل التفعيل
                      if (!await AppLock.unlock()) return;
                    }
                    await settings.setLock(on);
                  },
                ),
              ),
              const SizedBox(height: 8),
              const Text(
                'كل المعالجة على جهازك، ولا نرفع أي مستند لأي خادم.',
                style: TextStyle(color: Brand.muted, fontSize: 13),
              ),
              const _Label('الفلتر الافتراضي'),
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(14),
                  child: Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      for (final f in PageFilter.values)
                        ChoiceChip(
                          label: Text(f.label),
                          selected: settings.filter == f,
                          onSelected: (_) => settings.setFilter(f),
                          showCheckmark: false,
                          selectedColor: Brand.gold,
                          labelStyle: TextStyle(
                            color: settings.filter == f ? Brand.ink : Brand.text,
                            fontWeight: FontWeight.w600,
                          ),
                          backgroundColor: Brand.raised,
                          side: const BorderSide(color: Brand.line),
                          shape: const StadiumBorder(),
                        ),
                    ],
                  ),
                ),
              ),
              const _Label('عن التطبيق'),
              const Card(
                child: Padding(
                  padding: EdgeInsets.all(20),
                  child: Column(
                    children: [
                      CaproMark(size: 64),
                      SizedBox(height: 14),
                      CaproWordmark(size: 26),
                      SizedBox(height: 4),
                      Text('كابرو · الماسح الذكي للمستندات العربية', style: TextStyle(color: Brand.muted)),
                      SizedBox(height: 14),
                      Text('الإصدار 1.0.0', style: TextStyle(fontSize: 13, color: Brand.muted)),
                      SizedBox(height: 4),
                      Text('تطوير Ahmed A A Hajjaj', style: TextStyle(fontWeight: FontWeight.w600)),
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
}

class _Label extends StatelessWidget {
  const _Label(this.text);

  final String text;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(4, 22, 4, 10),
      child: Text(text, style: const TextStyle(color: Brand.muted, fontWeight: FontWeight.w600)),
    );
  }
}
