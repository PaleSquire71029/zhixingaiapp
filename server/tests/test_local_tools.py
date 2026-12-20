from datetime import datetime, timezone

from app.local_tools import resolve_local_datetime


def test_today_uses_host_timezone_and_weekday():
    value = resolve_local_datetime(
        "今天几号？",
        datetime(2026, 12, 20, 14, 43, tzinfo=timezone.utc),
    )
    assert value is not None
    assert "2026 年 12 月 20 日" in value
    assert "星期日" in value
    assert "UTC+00:00" in value


def test_relative_date_and_weekday_are_calculated_locally():
    value = resolve_local_datetime(
        "明天星期几",
        datetime(2026, 12, 20, 14, 43, tzinfo=timezone.utc),
    )
    assert value is not None
    assert "明天是 2026 年 12 月 21 日，星期一" in value


def test_current_time_includes_local_offset():
    value = resolve_local_datetime(
        "现在几点？",
        datetime(2026, 12, 20, 14, 43, 8, tzinfo=timezone.utc),
    )
    assert value is not None
    assert "14:43:08" in value
    assert "UTC+00:00" in value


def test_non_date_question_is_not_captured():
    assert resolve_local_datetime("今天应该先做什么？") is None
    assert resolve_local_datetime("帮我查一下明天的天气") is None
