import 'package:flutter/material.dart';

import '../core/layout.dart';
import '../core/theme.dart';
import '../models/doc_template.dart';
import 'template_fill_screen.dart';

// القوالب
class TemplatesScreen extends StatelessWidget {
  const TemplatesScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('القوالب')),
      body: GridView.builder(
        padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
        itemCount: templates.length,
        gridDelegate: SliverGridDelegateWithMaxCrossAxisExtent(
          maxCrossAxisExtent: context.isWide ? 360 : 600,
          mainAxisExtent: 150,
          mainAxisSpacing: 12,
          crossAxisSpacing: 12,
        ),
        itemBuilder: (context, i) {
          final t = templates[i];
          return Card(
            clipBehavior: Clip.antiAlias,
            child: InkWell(
              onTap: () => Navigator.of(context).push(
                MaterialPageRoute(builder: (_) => TemplateFillScreen(template: t)),
              ),
              child: Padding(
                padding: const EdgeInsets.all(18),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Container(
                          width: 40,
                          height: 40,
                          decoration: BoxDecoration(color: Brand.raised, borderRadius: BorderRadius.circular(12)),
                          child: const Icon(Icons.dashboard_customize_outlined, color: Brand.gold, size: 20),
                        ),
                        const SizedBox(width: 12),
                        Expanded(child: Text(t.title, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700))),
                      ],
                    ),
                    const Spacer(),
                    Text(
                      t.slots.map((s) => s.label).join(' · '),
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(color: Brand.muted, fontSize: 13, height: 1.5),
                    ),
                  ],
                ),
              ),
            ),
          );
        },
      ),
    );
  }
}
