"""Minecraft 26.1용 코드 수정. 프로젝트 루트에서 실행: python fix_26_1.py"""
import re
from pathlib import Path

RENAMES = [
    (r"\bResourceLocation\b", "Identifier"),
    (r"\bplayC2S\(", "serverboundPlay("),
    (r"\bplayS2C\(", "clientboundPlay("),
    (r"\bSoundEvents\.LEVER_CLICK\.value\(\)", "SoundEvents.LEVER_CLICK"),
]

HELPER = """
    private static void notifySound(net.minecraft.server.level.ServerPlayer p,
            net.minecraft.sounds.SoundEvent sound, net.minecraft.sounds.SoundSource source,
            float volume, float pitch) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                source, p.getX(), p.getY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
    }
"""

# 문자열/문자 리터럴은 통째로 건너뛰고, 괄호와 쉼표만 본다
TOKEN = re.compile(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|[(),]')


def fix_messages(code):
    """displayClientMessage(msg, true/false) 를 새 메서드로 바꾼다."""
    pos = 0
    while (start := code.find("displayClientMessage(", pos)) >= 0:
        depth, comma = 0, None
        pos = start + 1
        for m in TOKEN.finditer(code, start):
            t = m.group()
            if t == "(":
                depth += 1
            elif t == "," and depth == 1:
                comma = m.start()
            elif t == ")":
                depth -= 1
                if depth == 0:
                    flag = code[comma + 1:m.start()].strip() if comma else ""
                    if flag in ("true", "false"):
                        name = "sendOverlayMessage" if flag == "true" else "sendSystemMessage"
                        args = code[start + len("displayClientMessage"):comma]
                        code = code[:start] + name + args + code[m.start():]
                    else:
                        print("  직접 확인 필요: displayClientMessage")
                    break
    return code


for path in Path("src").rglob("*.java"):
    old = path.read_text(encoding="utf-8")
    new = old
    for pattern, repl in RENAMES:
        new = re.sub(pattern, repl, new)
    new = fix_messages(new)
    new, count = re.subn(r"\b(\w+(?:\(\))?(?:\.\w+(?:\(\))?)*)\.playNotifySound\(",
                         r"notifySound(\1, ", new)
    if count:
        end = new.rfind("}")
        new = new[:end] + HELPER + new[end:]
    if new != old:
        path.write_text(new, encoding="utf-8")
        print("수정:", path)
