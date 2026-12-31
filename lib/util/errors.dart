String readableMessage(Object error) {
  var text = error.toString().trim();
  for (final prefix in [
    'Exception: ',
    'Bad state: ',
    'FormatException: ',
    'StateError: ',
    'ArgumentError: ',
  ]) {
    if (text.startsWith(prefix)) {
      text = text.substring(prefix.length);
    }
  }
  return text.isEmpty ? '未知错误' : text;
}
