from __future__ import annotations

import re
from datetime import datetime, timedelta


_WEEKDAYS = ("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")
_DATE_MARKERS = (
    "几号", "几月几日", "几月几号", "日期", "星期几", "周几", "礼拜几", "哪一天",
)
_TIME_MARKERS = ("几点", "几时", "现在时间", "当前时间", "几点钟")
_DAY_OFFSETS = (("大后天", 3), ("后天", 2), ("明天", 1), ("前天", -2), ("昨天", -1))
_DAY_NAMES = {-2: "前天", -1: "昨天", 0: "今天", 1: "明天", 2: "后天", 3: "大后天"}


def _format_offset(value: datetime) -> str:
    offset = value.strftime("%z")
    if not offset:
        return value.tzname() or "本地时区"
    return f"UTC{offset[:3]}:{offset[3:]}"


def resolve_local_datetime(query: str, now: datetime | None = None) -> str | None:
    """Resolve clear date/time questions using the host device's local timezone."""
    cleaned = re.sub(r"\s+", "", query or "")
    has_date_cue = any(marker in cleaned for marker in _DATE_MARKERS)
    has_time_cue = any(marker in cleaned for marker in _TIME_MARKERS)
    has_relative_day = any(marker in cleaned for marker in ("今天", "明天", "后天", "昨天", "前天", "大后天"))
    if not (has_date_cue or has_time_cue):
        return None
    if has_relative_day and not (has_date_cue or has_time_cue):
        return None

    current = now.astimezone() if now is not None else datetime.now().astimezone()
    day_offset = 0
    for marker, offset in _DAY_OFFSETS:
        if marker in cleaned:
            day_offset = offset
            break
    target = current + timedelta(days=day_offset)
    zone_label = _format_offset(current)
    result: list[str] = []

    if has_date_cue or has_relative_day:
        day_name = _DAY_NAMES.get(day_offset, "目标日期")
        result.append(
            f"{day_name}是 {target.year} 年 {target.month} 月 {target.day} 日，"
            f"{_WEEKDAYS[target.weekday()]}。"
        )
    if has_time_cue:
        result.append(f"设备当前时间为 {current:%H:%M:%S}（{zone_label}）。")
    if not result:
        return None
    return f"按手机服务端当前系统时区（{zone_label}）：" + "".join(result)
