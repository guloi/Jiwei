String formatVisitedAt(int millisecondsSinceEpoch) {
  if (millisecondsSinceEpoch <= 0) return '';
  final value = DateTime.fromMillisecondsSinceEpoch(millisecondsSinceEpoch);
  String two(int part) => part.toString().padLeft(2, '0');
  return '${two(value.month)}-${two(value.day)} ${two(value.hour)}:${two(value.minute)}';
}
