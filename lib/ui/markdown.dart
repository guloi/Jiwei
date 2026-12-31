import 'package:flutter_markdown_plus/flutter_markdown_plus.dart';
import 'package:material_ui/material_ui.dart';

class AppMarkdown extends StatelessWidget {
  const AppMarkdown({
    super.key,
    required this.markdown,
    this.style,
    this.selectable = true,
  });

  final String markdown;
  final TextStyle? style;
  final bool selectable;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    final base = MarkdownStyleSheet.fromMaterialUiTheme(theme);
    final body = style ?? theme.textTheme.bodyLarge;
    final styleSheet = base.copyWith(
      p: body,
      h1: theme.textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.w800),
      h2: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.w800),
      h3: theme.textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
      h4: theme.textTheme.titleSmall?.copyWith(fontWeight: FontWeight.w700),
      strong: body?.copyWith(fontWeight: FontWeight.w800),
      em: body?.copyWith(fontStyle: FontStyle.italic),
      a: body?.copyWith(
        color: scheme.primary,
        decoration: TextDecoration.underline,
      ),
      code: body?.copyWith(
        fontFamily: 'monospace',
        fontSize: (theme.textTheme.bodyLarge?.fontSize ?? 16) * 0.92,
        backgroundColor: scheme.surfaceContainerHighest,
      ),
      blockquote: body?.copyWith(color: scheme.onSurfaceVariant),
      blockquotePadding: const EdgeInsets.all(14),
      blockquoteDecoration: BoxDecoration(
        color: scheme.secondaryContainer.withValues(alpha: 0.45),
        borderRadius: BorderRadius.circular(14),
        border: Border(
          left: BorderSide(color: scheme.secondary, width: 3),
        ),
      ),
      codeblockPadding: const EdgeInsets.all(14),
      codeblockDecoration: BoxDecoration(
        color: scheme.surfaceContainerHighest.withValues(alpha: 0.65),
        borderRadius: BorderRadius.circular(16),
      ),
      blockSpacing: 10,
      listIndent: 24,
      horizontalRuleDecoration: BoxDecoration(
        border: Border(
          top: BorderSide(color: scheme.outlineVariant.withValues(alpha: 0.6)),
        ),
      ),
    );
    return MarkdownBody(
      data: markdown,
      selectable: selectable,
      styleSheet: styleSheet,
      shrinkWrap: true,
    );
  }
}

String markdownToPlainPreview(String markdown, int maxChars) {
  var text = markdown
      .replaceAll(RegExp(r'```[\s\S]*?```'), ' ')
      .replaceAll(RegExp(r'[#>*_`~\[\]()]'), '')
      .replaceAll(RegExp(r'\s+'), ' ')
      .trim();
  if (text.length > maxChars) {
    text = '${text.substring(0, maxChars)}…';
  }
  return text;
}
