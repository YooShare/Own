#!/usr/bin/env python3
"""Offline, read-only checks for the supplied WeChat 8.0.81 ARM64 APK.

This verifier uses the repository's small standard-library DEX parser. It does
not execute the target, access a device, connect to DexClub, or mutate the APK.
"""
from __future__ import annotations

import argparse
import hashlib
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from scripts.apk_evidence.dex import Dex  # noqa: E402

EXPECTED_APK_SHA256 = "4b79d12f6ef12b396d3ba766553563f5010d8886057f37de01abc615f6a36b7a"
DEX_ENTRY = re.compile(r"classes(?:\d+)?\.dex")


def require(condition: bool, message: str) -> None:
    if not condition:
        raise SystemExit("FAIL: " + message)


def method_record(dex: Dex, class_data: int, signature: str):
    _, methods = dex.members(class_data)
    for index, access, code in methods:
        if dex.method(index) == signature:
            return index, access, code
    return None


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", nargs="?", type=Path,
                        default=ROOT / "WX/weixin8081android3220_0x28005111_arm64.apk")
    args = parser.parse_args()
    apk = args.apk.resolve(strict=True)
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    require(digest == EXPECTED_APK_SHA256, "APK SHA-256 differs from the reviewed sample")

    classes = {}
    with zipfile.ZipFile(apk) as archive:
        names = sorted(name for name in archive.namelist() if DEX_ENTRY.fullmatch(name))
        require(len(names) == 18, f"expected 18 DEX entries, found {len(names)}")
        for name in names:
            dex = Dex(archive.read(name), name)
            for definition, class_data in dex.classes():
                classes[definition["descriptor"]] = (dex, class_data, definition)

    def get_class(descriptor: str):
        require(descriptor in classes, "missing class " + descriptor)
        return classes[descriptor]

    # 8.0.81 retains the Tinker Application owner, but its body differs from 8.0.80.
    dex, data, definition = get_class("Lcom/tencent/mm/app/Application;")
    require(definition["super"] == "Lcom/tencent/tinker/loader/app/TinkerApplication;",
            "Application superclass is not TinkerApplication")
    attach = method_record(dex, data,
                           "Lcom/tencent/mm/app/Application;->attachBaseContext(Landroid/content/Context;)V")
    require(attach is not None and attach[2] != 0, "Application.attachBaseContext is missing")
    attach_evidence = dex.evidence(*attach)
    require("Lcom/tencent/tinker/loader/app/TinkerApplication;->attachBaseContext(Landroid/content/Context;)V"
            in attach_evidence["invokes"], "Application does not delegate attachBaseContext to Tinker")

    # Message model and inherited persistent fields.
    _, _, definition = get_class("Lcom/tencent/mm/storage/i9;")
    require(definition["super"] == "Loz0/q3;", "8.0.81 message model superclass changed")
    _, _, definition = get_class("Loz0/q3;")
    require(definition["super"] == "Ltm/d8;", "8.0.81 message base superclass changed")
    dex, base_data, _ = get_class("Ltm/d8;")
    base_fields, base_methods = dex.members(base_data)
    expected_fields = {
        "field_msgId:J", "field_msgSvrId:J", "field_type:I", "field_status:I",
        "field_isSend:I", "field_createTime:J", "field_talker:Ljava/lang/String;",
        "field_content:Ljava/lang/String;", "field_flag:I", "field_lvbuffer:[B",
    }
    actual_fields = {item["signature"].split("->", 1)[1] for item in base_fields}
    require(expected_fields.issubset(actual_fields), "message persistent field contract changed")
    expected_methods = {
        "Ltm/d8;->i1(I)V": "field_isSend:I",
        "Ltm/d8;->r1(Ljava/lang/String;)V": "field_talker:Ljava/lang/String;",
        "Ltm/d8;->q1(I)V": "field_status:I",
        "Ltm/d8;->Y0(Ljava/lang/String;)V": "field_content:Ljava/lang/String;",
        "Ltm/d8;->a1(J)V": "field_createTime:J",
        "Ltm/d8;->d1(I)V": "field_flag:I",
        "Ltm/d8;->setType(I)V": "field_type:I",
        "Ltm/d8;->w0()I": "field_flag:I",
    }
    for signature, field in expected_methods.items():
        record = method_record(dex, base_data, signature)
        require(record is not None, "missing verified message accessor " + signature)
        evidence = dex.evidence(*record)
        require(any(item["target"].endswith(field) for item in evidence["fields"]),
                "message accessor does not use " + field + ": " + signature)

    # Storage query and insertion contracts.
    dex, storage_data, _ = get_class("Lcom/tencent/mm/storage/j9;")
    get_by_svr = method_record(dex, storage_data,
        "Lcom/tencent/mm/storage/j9;->S3(Ljava/lang/String;J)Lcom/tencent/mm/storage/i9;")
    require(get_by_svr is not None, "getBySvrId signature is missing")
    get_by_svr_evidence = dex.evidence(*get_by_svr)
    require("getBySvrId" in get_by_svr_evidence["strings"]
            and "msgSvrId=?" in get_by_svr_evidence["strings"],
            "S3 is not statically identified as the msgSvrId lookup")
    insert = method_record(dex, storage_data,
        "Lcom/tencent/mm/storage/j9;->Dc(Lcom/tencent/mm/storage/i9;)J")
    require(insert is not None, "message insertion method signature is missing")
    insert_evidence = dex.evidence(*insert)
    require("MsgInfo processAddMsg insert db error" in insert_evidence["strings"]
            and "Lcom/tencent/mm/storage/j9;->Ec(Lcom/tencent/mm/storage/i9;ZZ)J" in insert_evidence["invokes"],
            "Dc is not tied to the message insertion chain")
    b3_dex, b3_data, _ = get_class("Lcom/tencent/mm/plugin/messenger/foundation/b3;")
    system_message = method_record(b3_dex, b3_data,
        "Lcom/tencent/mm/plugin/messenger/foundation/b3;->a(Ljava/lang/String;Ljava/lang/String;)V")
    require(system_message is not None, "system-message insertion caller is missing")
    system_evidence = b3_dex.evidence(*system_message)
    require("Lcom/tencent/mm/storage/j9;->Dc(Lcom/tencent/mm/storage/i9;)J" in system_evidence["invokes"],
            "system-message insertion caller no longer reaches Dc")

    # Service registry is exact and type-compatible for h2.hk().
    _, _, h2 = get_class("Lcom/tencent/mm/plugin/messenger/foundation/h2;")
    require(h2["super"] == "Ldn5/w;" and "Lgt3/c4;" in h2["interfaces"],
            "messenger foundation service hierarchy changed")
    _, _, gt3 = get_class("Lgt3/c4;")
    require("Lor0/a;" in gt3["interfaces"], "service interface no longer extends registry type")
    _, registry_data, _ = get_class("Ljr0/i1;")
    registry = method_record(get_class("Ljr0/i1;")[0], registry_data,
        "Ljr0/i1;->v(Ljava/lang/Class;)Lor0/a;")
    require(registry is not None and registry[1] & 0x8, "service registry v(Class) is not static")
    h2_dex, h2_data, _ = get_class("Lcom/tencent/mm/plugin/messenger/foundation/h2;")
    hk = method_record(h2_dex, h2_data,
        "Lcom/tencent/mm/plugin/messenger/foundation/h2;->hk()Lcom/tencent/mm/storage/j9;")
    require(hk is not None and not hk[1] & 0x8, "h2.hk() is not an instance storage getter")

    # SQLite wrapper owner and emoji limit getter are independently identified by structure/anchors.
    db_dex, db_data, _ = get_class("Lym5/d0;")
    db_methods = [db_dex.method(index) for index, _, _ in db_dex.members(db_data)[1]]
    require(any("(Ljava/lang/String;Ljava/lang/String;Landroid/content/ContentValues;)J" in method
                for method in db_methods), "ym5.d0 insert-like wrapper method missing")
    require(any("(Ljava/lang/String;Landroid/content/ContentValues;Ljava/lang/String;[Ljava/lang/String;)I" in method
                for method in db_methods), "ym5.d0 update wrapper method missing")
    owner_anchor = False
    for index, access, code in db_dex.members(db_data)[1]:
        if db_dex.method(index).endswith("-><init>()V"):
            owner_anchor = "MicroMsg.SqliteDB" in db_dex.evidence(index, access, code)["strings"]
    require(owner_anchor, "ym5.d0 SqliteDB string anchor missing")
    emoji_class = "Lcs/b0;"
    emoji_dex, emoji_data, _ = get_class(emoji_class)
    emoji = method_record(emoji_dex, emoji_data, "Lcs/b0;->a()I")
    require(emoji is not None and (emoji[1] & 0x9) == 0x9,
            "cs.b0.a()I is not public static")
    require("CustomEmojiMaxSize" in emoji_dex.evidence(*emoji)["strings"],
            "cs.b0.a()I does not contain the exact emoji-limit key")

    print("WeChat 8.0.81 static contract PASS")
    print("APK SHA-256=" + digest + "; DEX entries=" + str(len(names)))
    print("Message profile: i9 / j9 / h2.hk / jr0.i1.v / j9.Dc / j9.S3")
    print("DB wrapper: ym5.d0; emoji limit: cs.b0.a()I")
    print("Scope: static APK evidence only; no ART, device, Tinker runtime, or behavior claim")


if __name__ == "__main__":
    main()
