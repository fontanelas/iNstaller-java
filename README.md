# iNstaller

A small launcher to pack, share, install and play your games, with a console-style library.

![Windows only](https://img.shields.io/badge/platform-Windows%20only-0078D6)
![Java 21](https://img.shields.io/badge/Java-21-orange)

> **Windows only.** The program ships the Windows builds of JavaFX and libtorrent, and keeps its files in Windows folders. Linux and macOS are not supported.

![Library, Miami theme](docs/screenshots/library-miami.png)

*The games and artwork in these screenshots are made up.*

## Features

- **Library** with covers and background images from [SteamGridDB](https://www.steamgriddb.com/), search, keyboard navigation, play, edit and uninstall.
- **Packs:** turn a game folder into a single `.pack` file, signed with your own key. Anyone can create packs.
- **Safe install:** the signature and the content hash are checked, and you are asked before trusting a new key.
- **Download** from a `.torrent` file or a magnet link.
- **Sharing:** seed your packs with a built-in private tracker, no external server needed.
- **Background mode:** closing the window while something is running keeps it going next to the clock.
- **Themes:** Graphite, Midnight, Mocha, Miami, Snow, Mint and Lavender.
- **Languages:** English, Portuguese (Portugal), Spanish and French; follows the system, and can be changed in the side menu.
- **Sounds:** short interface sounds, which can be turned off in Settings.

## Screenshots

| Graphite theme | Side menu |
|---|---|
| ![Graphite theme](docs/screenshots/library-graphite.png) | ![Side menu](docs/screenshots/side-menu.png) |

| Sharing | Create pack |
|---|---|
| ![Sharing](docs/screenshots/sharing.png) | ![Create pack](docs/screenshots/create-pack.png) |

## Getting started

Download it from the [latest release](https://github.com/fontanelas/iNstaller-java/releases/latest). You need **Windows** (64-bit); Java is included.

- **Setup** (`...-windows-setup.exe`): installs it, with a Start menu entry.
- **Portable** (`...-windows-portable.zip`): unzip and run `iNstaller.exe`.

The files are not code signed, so Windows SmartScreen may warn you: choose **More info → Run anyway** if you trust them.

### Run from source

You need **JDK 21**.

```powershell
git clone https://github.com/fontanelas/iNstaller-java.git
cd iNstaller-java
.\gradlew.bat run
```

For covers and background images, create a free SteamGridDB API key and paste it in **Settings**.

## How it works

### Packs

A `.pack` is an uncompressed zip with four files:

| File | Contents |
|---|---|
| `metadata.json` | name, version, executable, arguments, Steam ID and SHA-256 of the content |
| `metadata.sig` | Ed25519 signature of the metadata |
| `pack.pub` | public key of whoever created the pack |
| `game.content` | the game folder, as tar + Zstandard |

The signature shows that a pack was not changed after it was signed, and by which key. It does **not** show that the game is safe: only trust keys of people you know.

### Sharing

**Sharing → Share a pack** writes a `<pack>.torrent` next to the pack. Send that file to your friends; they open it with **Download**. For friends outside your network, type your public address and forward ports **6969** (tracker) and **6881** (torrent) on your router. Only share games you have the right to share.

**Tip: use a VPN such as [Hamachi](https://vpn.net/).** The tracker uses plain HTTP, so someone on the network path could see its secret key and use it to download your pack. A VPN encrypts that traffic and you do not need to forward any ports:

1. Everyone installs Hamachi and joins the same network.
2. Before choosing the pack, type your Hamachi IPv4 address (it starts with `25.`) as the address your friends use. The address is saved inside the `.torrent`.
3. If Windows Firewall asks, allow iNstaller.

### Where things are kept

- Games: `<drive>\iNstaller\games`
- Downloaded packs: `<drive>\iNstaller\downloads`
- Library, settings, keys and covers: `%LOCALAPPDATA%\iNstaller`

Back up `%LOCALAPPDATA%\iNstaller\keys` if you create packs: it is what identifies you.

## Development

```powershell
.\gradlew.bat test
```

To run the tests before every commit, turn the hook on once per clone:

```powershell
git config core.hooksPath hooks
```

Built with Java 21, JavaFX (FXML + CSS), Gradle, Jackson, zstd-jni, Commons Compress and libtorrent4j.

## Authors

Made by [fontanelas](https://github.com/fontanelas), together with [Claude](https://claude.com/claude-code), Anthropic's AI assistant, which helped with the code, the interface and this README.

## Disclaimer

iNstaller is a tool to pack, share and install games. It comes with no games, and it is not meant for piracy. Only pack, share and download material that you own or have permission to distribute.

You are solely responsible for how you use it. The authors do not accept responsibility for the use of copyrighted material, for piracy or for any other unlawful use, nor for damage caused by packs created or shared by others.

## License

[MIT](LICENSE). The fonts and images listed below keep their own licenses.

## Credits

- Font: [Outfit](https://github.com/Outfitio/Outfit-Fonts), SIL Open Font License.
- Miami theme background: from [Wallhaven](https://wallhaven.cc/w/p917v3); it belongs to its author.
- Game artwork shown in the app comes from SteamGridDB and belongs to its authors.
