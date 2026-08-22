# EarthMC Chat

Client-side Fabric mod that splits EarthMC's chat into tabs — Global, Local, Town, Nation, DMs, and one tab per language channel you are actually in.

Built for **Minecraft 26.2**, **26.1** and **1.21.11**, one folder per version. Every version is the same mod with the same features and config.

## What it does

- **Tab bar** between the chat and the input box, visible whenever chat is open. Click a tab, or use `/emcchat tab <id>`.
- **Nothing is thrown away.** Vanilla drops filtered messages outright, so the mod keeps its own backlog and rewrites the chat hud when you switch tabs. Switching to Town shows the town messages that arrived while you were reading Global.
- **Unread counters** on tabs that received messages while you were elsewhere. Opening All clears every counter, since All shows all of it at once; the same applies to any tab that already covers another one's channels.
- **Unread indicator on the hud** while chat is closed — `G: 2  T: 1  WARN: 3` in a bottom corner, listing only the channels with something waiting.
- **Typing goes where you're looking.** Open the Town tab, start typing, and the mod runs `/tc` for you before the message leaves — so plain text lands in town chat, exactly as if you had switched by hand. `/nc`, `/local`, `/global`, `/german` and the rest work the same way. Anything starting with `/` is left alone.
- **Language tabs build themselves.** On join the mod runs `/ch list`, and it also watches for join/leave confirmations, so a tab appears the moment you `/ch join german`.
- **A Party tab appears only when you are in a party** — it shows up with the first `(P)` message and disappears when you leave.
- **Custom tabs** combining any set of channels, each remembering which of them you last talked in.
- **DMs answer themselves** — type in the DMs tab and it goes out as `/r`, no `/msg` needed.
- **Vote party filter.** EarthMC's crate spam (`Someone won 18 gold from a giant gold crate`) has three modes: **All tab only** (default — kept, but out of Global), **Off**, or **Rare only** (hides the common gold wins, keeps Totems, Tridents and 100+ gold).
- **Warnlist tab** collecting every ban, tempban, warning and kick. Mutes are recognised too but hidden unless you turn them on.
- **Settings screen** via Mod Menu, or `/emcchat settings`.
- Only active on EarthMC (matched by server address). Every other server behaves exactly like vanilla.

## Install

1. Fabric Loader 0.19.3+ and the Java version for your Minecraft version (25 for 26.x, 21 for 1.21.11).
2. [Fabric API](https://modrinth.com/mod/fabric-api).
3. Grab the jar for your Minecraft version from [Releases](https://github.com/JR1258/EarthMC-Chat-Tabs/releases) and drop it in `mods/`.

Client-side only — nothing to install on a server.

## Build

```bash
cd 26.2 && ./gradlew build      # or 26.1.x, or 1.21.11
```

Output lands in `build/libs/`. To have each build drop straight into your Minecraft mods folder, create a `local.properties` next to `build.gradle`:

```
mods_dir=/path/to/your/instance/mods
```

That file is never committed. Without it the build just produces the jar.

`./gradlew runClient` starts a separate dev client with only this mod loaded.

## Versions

| Folder | Minecraft | Java | Notes |
| --- | --- | --- | --- |
| `26.2/` | 26.2 | 25 | The version developed against |
| `26.1.x/` | 26.1–26.1.2 | 25 | Identical source except one file |
| `1.21.11/` | 1.21.11 | 21 | Pre-rework rendering and chat types |

The three trees are near-identical on purpose. Everything version-specific is funnelled into `util/Vanilla.java`, which is the only file that differs between 26.2 and 26.1 — 26.2 split the hud and the screen stack out of `Gui`, so `Gui.getChat()` became `Gui.hud.getChat()` and `Minecraft.screen` became `Gui.screen()`.

1.21.11 needs more than that, all of it mechanical:

- **Rendering** goes through `GuiGraphics` and `render(…)` rather than `GuiGraphicsExtractor` and `extractRenderState(…)`; `graphics.text` is `graphics.drawString`.
- **`GuiMessage`** lives in `net.minecraft.client`, not `net.minecraft.client.multiplayer.chat`, and carries no `GuiMessageSource` — so the mod flags its own output through `ClientFeedback` instead of reading the message source.
- **The hud** uses `HudRenderCallback`; `HudElementRegistry` does not exist yet.
- **Fabric API** still called it `ClientCommandManager` rather than `ClientCommands`.
- **Mappings**: 1.21.11 is still obfuscated, so its build declares `mappings loom.officialMojangMappings()` and uses `modImplementation`. The 26.x jars ship de-obfuscated, so those builds declare neither.

Input handling, the mixin structure and everything above the rendering layer are unchanged across all three.

## How channels are recognised

Formats confirmed from live EarthMC captures:

| Channel | What arrives in chat |
| --- | --- |
| Global | `🌎 [Nation\|Town] Player: message` — leading emoji are purchased badges, not a channel marker, and townless players have no bracket at all, so global is also the catch-all |
| Local | `[Local] Player: message` |
| Town | `[Town Chat] Player: message` |
| Nation | `[Nation Chat\|Nile] Player: message` |
| Trade | `[Trade] Player: message` |
| Discord | `Premium [Discord] someone: message` (rank printed before the tag) |
| Crates | `Someone won 18 gold from a giant gold crate` |
| Party | `(P) Player → message`, sent with `/pc` |
| Warnlist | `Staff banned Player for 'reason'`, plus tempbans, warns, mutes and kicks |
| DMs | `[me → me] message` — note the `→` (U+2192), not `->` |
| System | `» You have joined the channel: local.`, crate/vote lines, deaths |

Language channels are assumed to follow the same scheme (`[German] …`) but have not been seen live yet. If one lands in Global, fix it like this:

1. Talk in the channel.
2. Find the line in `logs/latest.log` — messages are logged there even while a tab is hiding them.
3. Edit the `match` regex for that channel in `config/emcchat.json`, then `/emcchat reload`.

`match` patterns run against the plain text; `styleMatch` patterns run against the text with `§` colour codes, for channels that only differ by colour. Channels are tested in file order, first match wins, and anything unmatched goes to `fallbackChannel`.

The config carries a `configVersion`. When the shipped patterns are corrected in a later build the old file is copied to `emcchat.json.bak` and the file is brought up to date:

- **Tabs you created are kept**, as are built-in tabs whose channel list you changed. Untouched built-in tabs are refreshed so they pick up new fields, and built-in tabs added since your file was written are appended.
- **Shipped channels are replaced**, since corrected chat patterns are the whole point of an upgrade. Channels you added yourself are kept and matched first.

## Channel tracking

Which channels you are in comes from two places, both configurable as regexes:

- the reply to `/ch list` — `You are currently in trade (read), … and local (read).`
- live confirmations — `» You have joined the channel: german.`

Joining or leaving a language channel adds or removes its tab immediately, without a resync.

## Sending

Type in a tab and the mod moves you into that tab's channel first, the way you would by hand: it issues `/tc`, `/nc`, `/local`, `/global`, `/german`, `/pc` and so on the moment you start typing, then your message goes out as plain chat. Every EarthMC channel command works this way — `/x` on its own switches you, `/x <message>` sends one message without switching.

It tracks which channel you are in, including when you switch by hand, so a command only goes out when one is actually needed. Anything you type starting with `/` is left alone.

DMs are the exception: you cannot switch into them, so a channel may instead carry a `messagePrefix`, which wraps each message rather than moving you. `dm` uses `/r`, so typing in the DMs tab replies to whoever messaged you last.

A channel with neither (Discord, server notices) cannot be routed to. If you put such a channel on a tab and type there, you get a one-off warning rather than a message silently going to the wrong channel.

## Vote party filter

Crate wins are matched by `cratePattern`, whose first group is the gold amount and second the item name. A win counts as rare when it is at least `rareGoldThreshold` gold (default 100) or the item is in `rareCrateItems` (default Totem of Undying, Trident). From ~2,100 real wins in the logs, that splits as 16/18/20/32 gold = common, 100 gold + Totem + Trident = rare.

| Mode | Behaviour |
| --- | --- |
| `ALL_TAB` | Every win is kept, in a `crate` channel that only the All tab shows |
| `OFF` | Dropped entirely |
| `RARE` | Common wins dropped; rare wins shown like any other server notice, so Global shows them too |

## Unread indicator

With chat closed there is no tab bar, so unread counts are printed in a bottom corner instead: the tab's short label, a colon and the count, coloured to match the channel — `G: 2  T: 1  N: 12  DM: 1  WARN: 3`. Only channels with something waiting appear, and the whole line disappears when nothing is unread. The All tab is skipped, since it would just repeat every other count, as is whichever tab is currently selected.

Short labels come from each tab's `shortTitle` (`G`, `L`, `T`, `N`, `DM`, `WARN`, `P`); tabs without one — the language tabs — fall back to the first three letters of their name, so German shows as `GER`.

The corner is set by `hudAlign`, independent of `tabAlign`. If the line would run into the hotbar (small window, or a large gui scale) it lifts above it rather than drawing over the slots.

## Combined tabs

A tab can carry any set of channels:

```bash
/emcchat addtab Home nation town local
```

You only have to invent the name — the channel list tab-completes as you type, and channels you have already named drop out of the suggestions. `/emcchat removetab` and `/emcchat tab` complete from the tabs actually on the bar — a tab folded away behind a wider one is not offered, though typing its id by hand still removes it. Underscores in the name become spaces, so `/emcchat addtab Home_Base nation town local` gives you a tab labelled **Home Base**; quoting works too.

Adding it **folds away the tabs it replaces**: with a nation/town/local tab on the bar, the separate Local, Town and Nation tabs disappear, and the unread indicator stops listing them individually too. Remove the combined tab and they come straight back — nothing is deleted, just hidden while something wider covers it. The All tab is exempt on both sides, since it would otherwise swallow the whole bar. Set `hideBundledTabs` to false to keep everything on screen.

Messages typed there go to the first channel listed, until you switch by hand — `/tc` while the tab is open — after which **that tab remembers town**. Click away to Global, come back, and you are put back in town chat rather than nation. Each tab keeps its own memory, reset when you disconnect.

Because a combined tab does not say which of its channels you are writing to, the channel name sits in the empty input box in that channel's colour, at the same brightness as the tab labels — right where your first character will land — and disappears the moment you type. It is drawn above the input box's backdrop but below the blinking cursor, so the cursor stays visible on top of it. Tabs with only one channel you can actually write to get no hint — Global carries system and Discord messages as well, but there is only one of them you can talk in, so naming it would say nothing. The All tab always shows one, since it never switches you anywhere on its own.

The tab bar steps aside only while the command suggestion popup is actually on screen, so it never covers the suggestions but stays clickable while you type an ordinary message.

## Command replies

Run a command from the Town tab and its reply shows up there, not only in Global.

Nothing in the chat protocol marks a message as a reply to a command — the server just sends text — so it has to be inferred. Two filters do that.

**Recognise chat, not commands.** Every plugin prints command output differently, so listing what a reply looks like is open-ended. Player chat is not: whatever the channel, it ends in `Name: message`. So `playerChatPatterns` identifies somebody talking — badges, brackets, rank prefix, name, colon — and anything matching is never treated as a reply. Measured over 55,000 real chat lines, this recognises 76% of everything that no channel pattern claimed.

**A short window.** For `commandEchoTicks` (1 second by default) after you send a command, whatever is left is also shown in the tab that was open.

The extra visibility is **additive** — a message is never taken away from the tab it belongs to, so anything caught by mistake is shown twice rather than going missing. Together the two filters leave about 4% of chat echo-eligible, which works out at roughly one stray line per thirty commands.

Set `echoCommandOutput` to false to switch it off, or lower `commandEchoTicks` to narrow the window further.

## Chat Patches

Chat Patches puts its search bar in the same strip above the input box that the tab bar uses, so the two overlap. When it is installed, this mod moves the search bar above the tabs instead.

The strip drawn behind the search bar is filled from fixed coordinates rather than from the widget, so it is matched **by its geometry** — Chat Patches' own `SEARCH_X`, `SEARCH_Y_OFFSET` and `SEARCH_HEIGHT` — and redrawn wherever the field now sits.

That is deliberately not done by injecting into the method that draws it. Mixin names merged handlers `handler$<token>$<modid>$<method>`, where the token is the mixin class's **index in load order** — so it changes whenever any mod is added or removed, not just between versions. Matching on coordinates depends on nothing but their own constants.

Set `moveChatPatchesSearchBar` to false to leave its search bar where it is.

## Other chat mods

Anything another mod puts in front of a message is removed before the channel patterns run, and only for matching — what you see on screen is the message exactly as it arrived.

This exists for **Chat Patches' timestamps**. It prepends something like `[16:21:13] ` while the message is still on its way to the chat hud, so every `^`-anchored pattern would miss and all chat would fall into the fallback channel. Over 55,000 real chat lines, a timestamp misclassified 45,626 of them; with stripping, all 55,435 classify exactly as they do untimestamped, for `[16:21:13]`, `16:21`, `[4:21:13 PM]` and a leading date as well.

`ignoredPrefixPatterns` holds the patterns, so an unusual timestamp format can be added without a rebuild.

## Warnlist

Staff punishments are matched by the verb after the staff member's name — `banned`, `tempbanned`, `unbanned`, `warned`, `unwarned`, `muted`, `tempmuted`, `unmuted`, `kicked` — and collected into their own tab instead of scrolling past in Global.

Mutes are matched separately by `mutePattern` and hidden unless `showMutes` is on, since they are the noisiest of the set. Because the pattern anchors to the start of the line, ordinary chat that happens to mention a ban is unaffected.

## Commands

| Command | What it does |
| --- | --- |
| `/emcchat` | Status: active tabs, unread counts, stored messages |
| `/emcchat settings` | Open the settings screen |
| `/emcchat reload` | Re-read `config/emcchat.json` |
| `/emcchat config` | Print the config file path |
| `/emcchat channels` | List known channels and their send commands |
| `/emcchat sync` | Re-run `/ch list` and rebuild language tabs |
| `/emcchat tab <id>` | Switch tabs (completes tab names) |
| `/emcchat addtab <title> <channels…>` | Add a tab covering one or more channels (completes channel names) |
| `/emcchat removetab <id>` | Remove a tab (completes tab names) |

## Config

`config/emcchat.json`

| Key | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Master switch |
| `onlyOnEarthMC` | `true` | Stay out of the way on other servers |
| `serverHosts` | `["earthmc.net"]` | Addresses treated as EarthMC |
| `showUnreadCounts` | `true` | Draw an unread count on tabs, e.g. `Town 3` |
| `tabAlign` | `RIGHT` | Which side the tab bar sits on |
| `tabBarLift` | `0` | Extra pixels between the tab bar and the input box |
| `moveChatPatchesSearchBar` | `true` | Move Chat Patches' search bar above the tabs |
| `hudAlign` | `LEFT` | Which bottom corner the unread indicator sits in |
| `hideBundledTabs` | `true` | Hide tabs whose channels a wider tab already carries |
| `autoSyncLanguageChannels` | `true` | Run `/ch list` on join |
| `hideAutoSyncOutput` | `true` | Hide the reply that the auto-sync itself triggered |
| `maxStoredMessages` | `500` | Backlog kept across all tabs |
| `fallbackChannel` | `"global"` | Where unmatched messages go |
| `echoCommandOutput` | `true` | Also show a command's reply in the tab you ran it from |
| `commandEchoTicks` | `20` | How long after a command unmatched messages count as its reply |
| `playerChatPatterns` | see file | Shapes that mean "a player is talking", never echoed |
| `crateMessages` | `ALL_TAB` | `ALL_TAB`, `OFF` or `RARE` |
| `rareGoldThreshold` | `100` | Gold wins at or above this count as rare |
| `rareCrateItems` | Totem, Trident | Item wins that count as rare |
| `showMutes` | `false` | Include mutes in the Warnlist tab |

`channels` defines how a channel is recognised (`match`, `styleMatch`) and written to (`sendCommand`). `tabs` defines the bar itself — each tab lists the channel ids it shows, and `"*"` means everything.
