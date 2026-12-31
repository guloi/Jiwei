import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../data/models.dart';
import '../../state/settings_controller.dart';

class PressableCard extends StatefulWidget {
  const PressableCard({
    super.key,
    required this.child,
    this.onTap,
    this.padding = const EdgeInsets.all(20),
    this.color,
    this.borderRadius,
    this.outlined = false,
  });

  final Widget child;
  final VoidCallback? onTap;
  final EdgeInsetsGeometry padding;
  final Color? color;
  final BorderRadius? borderRadius;
  final bool outlined;

  @override
  State<PressableCard> createState() => _PressableCardState();
}

class _PressableCardState extends State<PressableCard> {
  bool _pressed = false;

  void _handleTap() {
    final settings = context.read<SettingsController>().settings;
    if (settings.featureEnabled(FeatureFlag.hapticFeedback)) {
      HapticFeedback.lightImpact();
    }
    widget.onTap?.call();
  }

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsController>().settings;
    final motion = settings.featureEnabled(FeatureFlag.motion);
    final scheme = Theme.of(context).colorScheme;
    final radius = widget.borderRadius ?? BorderRadius.circular(26);
    final shape = RoundedRectangleBorder(
      borderRadius: radius,
      side: widget.outlined
          ? BorderSide(color: scheme.outlineVariant.withValues(alpha: 0.65))
          : BorderSide.none,
    );
    return AnimatedScale(
      scale: motion && _pressed ? 0.975 : 1,
      duration: Duration(milliseconds: motion ? 180 : 0),
      curve: Curves.easeOutBack,
      child: Card(
        color: widget.color ?? scheme.surfaceContainerLow,
        elevation: 0,
        margin: EdgeInsets.zero,
        clipBehavior: Clip.antiAlias,
        shape: shape,
        child: InkWell(
          onTap: widget.onTap == null ? null : _handleTap,
          onHighlightChanged: motion
              ? (value) {
                  if (mounted) setState(() => _pressed = value);
                }
              : null,
          borderRadius: radius,
          splashColor: scheme.primary.withValues(alpha: 0.08),
          highlightColor: scheme.primary.withValues(alpha: 0.04),
          child: Padding(padding: widget.padding, child: widget.child),
        ),
      ),
    );
  }
}
