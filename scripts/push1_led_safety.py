"""Shared predicates for the Push 1 static-row LED safety guard."""

FORBIDDEN_STATIC_ROW_COLOR_TOKENS = (
    "PUSH1_COLOR2_",
    "BUTTON_COLOR2_ON",
    "BUTTON_COLOR2_OFF",
)


def find_forbidden_static_row_colors(source: str) -> tuple[str, ...]:
    """Return every RGB/blink token forbidden in the static Push 1 button row."""
    return tuple(token for token in FORBIDDEN_STATIC_ROW_COLOR_TOKENS if token in source)
