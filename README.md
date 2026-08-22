# EarthMC Chat Tabs

Client-side Fabric mod that splits [EarthMC](https://earthmc.net)'s chat into tabs.

## Install

Grab the jar for your Minecraft version from [Releases](https://github.com/JR1258/EarthMC-Chat-Tabs/releases) and drop it in `mods/`. Needs Fabric Loader 0.19.3+ and [Fabric API](https://modrinth.com/mod/fabric-api). Client-side only — nothing to install on a server.

| Jar | Minecraft | Java |
| --- | --- | --- |
| `+26.2` | 26.2 | 25 |
| `+26.1` | 26.1 – 26.1.2 | 25 |
| `+1.21.11` | 1.21.11 | 21 |

## What it does

- **Tabs** for Global, Local, Town, Nation, DMs and Warnlist, plus Party and language tabs that appear only while you are actually in those channels. Nothing is thrown away — switching tabs restores that channel's backlog.
- **Typing follows the tab.** Open Town, start typing, and it runs `/tc` for you. Combined tabs remember which channel you last talked in; DMs reply with `/r`.
- **Unread counts** on the tabs, and in a screen corner while chat is closed.
- **Vote party filter** — crate spam kept out of Global, hidden entirely, or reduced to rare wins only.
- **Custom tabs** combining any channels: `/emcchat addtab Home_Base nation town local`. They fold away the tabs they replace.
- **Settings** through Mod Menu or `/emcchat settings`; everything else lives in `config/emcchat.json`.

## How channels are recognised

EarthMC only documents its global chat format, so the patterns here were built by measuring roughly 55,000 lines of real chat. They are plain regexes in the config, so a server-side format change is an edit and a `/emcchat reload` rather than a new build.

## Building

```bash
cd 26.2 && ./gradlew build      # or 26.1.x, or 1.21.11
```

The three folders are near-identical; version-specific code is confined to `util/Vanilla.java`. To have builds land straight in your mods folder, put `mods_dir=/path/to/instance/mods` in a `local.properties` beside `build.gradle` — that file is not committed.

## Credits

- [EarthMC](https://earthmc.net) and its [docs](https://earthmc.net/docs/chat), which describe the global chat format.
- [Chatting](https://modrinth.com/mod/chatting) by Polyfrost — the tabbed-chat mod this set out to be an EarthMC-specific answer to.
- [Chatty](https://github.com/jwkerr/Chatty) by jwkerr — its source confirmed EarthMC's private-message format when nothing else documented it.
- [Chat Patches](https://modrinth.com/mod/chatpatches) by obro1961 — this mod moves its search bar clear of the tab bar and works around its timestamps.
- [Fabric](https://fabricmc.net) (Loader, API and Loom), [Mixin](https://github.com/SpongePowered/Mixin) by SpongePowered, and [Mod Menu](https://modrinth.com/mod/modmenu) by Terraformers.
- Written with [Claude Code](https://claude.com/claude-code).

## Licence

GPL-3.0. See [LICENSE](LICENSE).
