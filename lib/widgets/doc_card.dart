import 'package:flutter/material.dart';

import '../core/theme.dart';
import '../models/scan_doc.dart';
import '../services/storage.dart';

class DocCard extends StatelessWidget {
  const DocCard({super.key, required this.doc, required this.onTap, this.onMore});

  final ScanDoc doc;
  final VoidCallback onTap;
  final VoidCallback? onMore;

  @override
  Widget build(BuildContext context) {
    final cover = doc.cover;

    return Card(
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        onLongPress: onMore,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Expanded(
              child: Container(
                color: Brand.raised,
                padding: const EdgeInsets.all(10),
                child: cover == null
                    ? const Icon(Icons.description_outlined, color: Brand.muted)
                    : ClipRRect(
                        borderRadius: BorderRadius.circular(8),
                        child: Image.file(
                          Storage.i.file(cover),
                          fit: BoxFit.cover,
                          cacheWidth: 420,
                          errorBuilder: (_, __, ___) => const Icon(Icons.broken_image_outlined, color: Brand.muted),
                        ),
                      ),
              ),
            ),
            Padding(
              padding: const EdgeInsetsDirectional.fromSTEB(12, 10, 4, 10),
              child: Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(doc.title, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w600)),
                        const SizedBox(height: 2),
                        Text(
                          '${doc.pages.length} ${doc.pages.length == 1 ? 'صفحة' : 'صفحات'}',
                          style: const TextStyle(fontSize: 12, color: Brand.muted),
                        ),
                      ],
                    ),
                  ),
                  if (onMore != null)
                    IconButton(
                      tooltip: 'خيارات',
                      onPressed: onMore,
                      icon: const Icon(Icons.more_vert, color: Brand.muted),
                    ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
