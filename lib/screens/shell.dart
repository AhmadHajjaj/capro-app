import 'package:flutter/material.dart';

import '../core/layout.dart';
import '../core/theme.dart';
import '../widgets/logo.dart';
import 'home_screen.dart';
import 'merge_screen.dart';
import 'scan_flow.dart';
import 'settings_screen.dart';
import 'templates_screen.dart';

// الهيكل: شريط سفلي للجوال وشريط جانبي للآيباد
class Shell extends StatefulWidget {
  const Shell({super.key});

  @override
  State<Shell> createState() => _ShellState();
}

class _ShellState extends State<Shell> {
  int _tab = 0;

  static const _tabs = [
    (icon: Icons.folder_outlined, active: Icons.folder, label: 'المستندات'),
    (icon: Icons.dashboard_customize_outlined, active: Icons.dashboard_customize, label: 'القوالب'),
    (icon: Icons.merge_type_outlined, active: Icons.merge_type, label: 'دمج PDF'),
    (icon: Icons.settings_outlined, active: Icons.settings, label: 'الإعدادات'),
  ];

  Widget get _body => switch (_tab) {
        0 => const HomeScreen(),
        1 => const TemplatesScreen(),
        2 => const MergeScreen(),
        _ => const SettingsScreen(),
      };

  @override
  Widget build(BuildContext context) {
    if (context.isWide) {
      return Scaffold(
        body: SafeArea(
          child: Row(
            children: [
              NavigationRail(
                selectedIndex: _tab,
                onDestinationSelected: (i) => setState(() => _tab = i),
                labelType: NavigationRailLabelType.all,
                minWidth: 96,
                leading: Padding(
                  padding: const EdgeInsets.only(top: 8, bottom: 20),
                  child: Column(
                    children: [
                      const CaproMark(size: 48),
                      const SizedBox(height: 20),
                      FloatingActionButton(
                        heroTag: 'scan',
                        tooltip: 'مسح جديد',
                        onPressed: () => showScanSheet(context),
                        child: const Icon(Icons.document_scanner),
                      ),
                    ],
                  ),
                ),
                destinations: [
                  for (final t in _tabs)
                    NavigationRailDestination(icon: Icon(t.icon), selectedIcon: Icon(t.active), label: Text(t.label)),
                ],
              ),
              const VerticalDivider(width: 1, color: Brand.line),
              Expanded(child: _body),
            ],
          ),
        ),
      );
    }

    return Scaffold(
      body: _body,
      floatingActionButton: _tab == 0
          ? FloatingActionButton.extended(
              heroTag: 'scan',
              onPressed: () => showScanSheet(context),
              icon: const Icon(Icons.document_scanner),
              label: const Text('مسح', style: TextStyle(fontWeight: FontWeight.w700)),
            )
          : null,
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tab,
        onDestinationSelected: (i) => setState(() => _tab = i),
        destinations: [
          for (final t in _tabs)
            NavigationDestination(icon: Icon(t.icon), selectedIcon: Icon(t.active, color: Brand.gold), label: t.label),
        ],
      ),
    );
  }
}
