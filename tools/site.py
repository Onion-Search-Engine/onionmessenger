"""Writes the pages of the website.

    python3 tools/site.py website [https://address.of.the.site]

With the address, pages also get what search engines and previews in other apps need in absolute
form: canonical links, sitemap.xml, robots.txt and the preview picture. Without it, every link is
relative and the same files work anywhere, including on an onion service.

Pictures are made smaller with cwebp (brew install webp). The results are kept next to the originals.
"""
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

OUT = Path(sys.argv[1])
BASE = sys.argv[2].rstrip("/") + "/" if len(sys.argv) > 2 else None
COMPANY = "Onion Search Engine LLC"

# For a new release, change the first three. The certificate stays the same.
VERSION = "0.20.3-beta"
APK_SHA256 = "d6d21f99bdb65853650beefdc4801db8da85936191eb33f9bf4e0ab6c14ad25e"
APK_SIZE = "62 MB"
CERTIFICATE_SHA256 = "5d3c7677d043073d7c15a943c4e63682c9e7b9990921f153da6a19f844666d20"
REPOSITORY = "https://github.com/Onion-Search-Engine/onionmessenger"
RELEASE = f"{REPOSITORY}/releases/tag/v{VERSION}"
APK = f"{REPOSITORY}/releases/download/v{VERSION}/onion-messenger-{VERSION}.apk"
PLAY = "https://play.google.com/store/apps/details?id=com.onionmessenger.app"

NAV = [("index.html", "Overview"), ("download.html", "Download"), ("app.html", "The app"), ("architecture.html", "How it works"),
       ("security.html", "Security"), ("roadmap.html", "Roadmap"), ("contact.html", "Contact")]

WARNING = """<p class="warning"><strong>Experimental beta, not audited.</strong> Nobody has independently reviewed this software, including its encryption. Do not use it where your safety depends on secrecy.</p>"""

SHOTS = [
    ("Getting started", "No phone number, no account. A name is enough.", [
        ("welcome", "Welcome", "Choose a name, or import a profile you exported earlier."),
        ("my-code", "My code", "Show your QR code to a contact, or share it as text."),
        ("add-contact", "Add contact", "Scan or paste their code, and send a few words with your request."),
        ("requests", "Contact requests", "Accept, decline or block. The other person learns nothing until you accept."),
        ("invitation", "Invitations", "A code that works for one request, within 24 hours."),
        ("verify", "Verify contact", "Compare a number on both phones to be sure who you are talking to."),
    ]),
    ("Talking", "Text, pictures and files of up to 100 MB.", [
        ("chats", "Chats", "Your contacts with their latest message, and the connections in use at the top."),
        ("chat", "A conversation", "Each message shows whether it is waiting or has been delivered. Pictures you receive appear in the chat."),
        ("send-file", "Sending a file", "The app says what happens to hidden details before anything leaves the phone."),
        ("open-file", "Opening a file", "Nothing is opened in another app until you say so."),
        ("emoji", "Emoji", "Pick them from the message field. They look the same on every phone, and nothing is downloaded."),
        ("chats-dark", "Dark theme", "Follows the setting of your phone."),
        ("contact", "Contact details", "Rename, verify or remove a contact."),
        ("disappearing", "Disappearing messages", "Agreed with the contact for each chat. A chat can also be hidden under a code."),
        ("voice", "Voice messages", "Change your voice on the phone before sending: woman, man, child, deep or robot. Listen first."),
        ("call", "Voice calls", "Straight to the other phone, over Tor too. Your voice can be changed during the call."),
        ("video-call", "Video calls", "The camera stays off until you turn it on. Faces are covered before the picture leaves the phone."),
    ]),
    ("If your phone is taken", "Protection for the moment someone else holds it.", [
        ("privacy", "Lock and privacy", "An app password, an emergency PIN that erases everything, and blocked screenshots."),
        ("disguise", "A disguised icon", "The app can appear as a calculator, notes or weather app."),
        ("lock", "Locked", "Nothing on the lock screen says what the app is."),
    ]),
    ("Making it yours", "Each choice says what it means for your privacy.", [
        ("settings", "Settings", "Everything in one menu, with the current choice on each entry."),
        ("connections", "Connections", "Each one says what it reveals. Only Tor is on at first."),
        ("profile", "Profile", "An optional picture, sent encrypted to your contacts."),
        ("background", "Running in the background", "Why the app has to stay awake, and how to allow it."),
        ("data", "Data and downloads", "Pictures, videos and voice are made smaller on the phone before sending, with hidden details removed."),
        ("check", "Connection check", "What may be stopping messages, from what the phone already knows. Nothing is sent to check."),
        ("guide", "Safety guide", "Short advice for people at risk, readable without internet, in eleven languages."),
        ("backup", "Backup", "Export your profile to a file protected by a password, and import it on another phone."),
        ("share-app", "Share the app", "Pass on the installation file without internet, or show the way to this website."),
        ("calculator", "A calculator that works", "Disguised, the app opens as a real calculator. The right code, then “=”, opens your chats."),
        ("cover", "Cover faces", "Faces are found on the phone and blurred; drag over anything else to cover it."),
        ("updates", "New versions", "If you wish, the app looks for them over Tor once a day. Nothing is downloaded."),
        ("chats-arabic", "Eleven languages", "Arabic and Persian read from right to left."),
    ]),
]


def shot(name, alt):
    return f'<img src="screenshots/{name}.webp" alt="{alt}" width="540" height="1200" loading="lazy">'


def gallery():
    parts = []
    for title, lead, shots in SHOTS:
        figures = "".join(
            f"""
        <figure>
          {shot(name, f"Onion Messenger for Android, screen: {caption}")}
          <figcaption><strong>{caption}</strong> {text}</figcaption>
        </figure>""" for name, caption, text in shots)
        parts.append(f"""
    <section class="wide">
      <h2>{title}</h2>
      <p class="lead">{lead}</p>
      <div class="shots">{figures}
      </div>
    </section>""")
    return "".join(parts)


# The layers of the onion are the layers of protection, from the network to the message.
RINGS = """<svg class="rings" viewBox="0 0 640 640" role="img" aria-labelledby="rings-title">
          <title id="rings-title">A message inside three layers: the network, the encrypted connection and the Double Ratchet</title>
          <defs>
            <path id="r1" d="M56,320 A264,264 0 0 1 584,320"/>
            <path id="r2" d="M121,320 A199,199 0 0 1 519,320"/>
            <path id="r3" d="M186,320 A134,134 0 0 1 454,320"/>
          </defs>
          <circle class="ring1" cx="320" cy="320" r="304"/>
          <circle class="ring2" cx="320" cy="320" r="238"/>
          <circle class="ring3" cx="320" cy="320" r="173"/>
          <circle class="core" cx="320" cy="320" r="112"/>
          <text><textPath href="#r1" startOffset="50%">Tor, I2P, Wi-Fi or Bluetooth</textPath></text>
          <text><textPath href="#r2" startOffset="50%">X25519 + ML-KEM-768</textPath></text>
          <text><textPath href="#r3" startOffset="50%">Double Ratchet</textPath></text>
          <image href="logo.webp" x="216" y="212" width="208" height="208"/>
        </svg>"""

INDEX = f"""
    <section class="hero">
      <div class="hero-inner">
        <div class="hero-text">
          <h1>Private messages, straight from phone to phone</h1>
          <p>Onion Messenger is a peer-to-peer messenger for Android. Text, pictures and files travel through Tor directly to the other person. No server in between, no phone number, no account.</p>
          <p class="actions"><a class="button" href="download.html">Get the beta</a> <a class="button" href="{PLAY}">Get it on Google Play</a> <a class="quiet" href="app.html">See the app</a> <a class="quiet" href="security.html">How it protects you</a></p>
        </div>
        {RINGS}
      </div>
    </section>
    <div class="band">{WARNING}</div>

    <section class="wide intro">
      <div>
        <h2>Like any messenger, minus the middleman</h2>
        <p class="lead">Most apps hand your messages to a company's server. Here the two phones find each other and talk directly. If your contact is offline, the message waits on your phone and leaves when they are back.</p>
        <p>The app is free software, with its <a href="{REPOSITORY}">source code on GitHub</a>. It comes in eleven languages: English, German, French, Spanish, Portuguese, Russian, Chinese, Korean, Japanese, Arabic and Persian. The translations still need review by native speakers.</p>
      </div>
      <div class="phones">
        {shot("chats", "List of chats in Onion Messenger, connected over Tor")}
        {shot("chat", "A conversation with messages, a document and a picture")}
        {shot("connections", "Connection settings: Tor, I2P, direct IP, Bluetooth and Wi-Fi")}
      </div>
    </section>

    <section class="wide">
      <h2>What it does</h2>
      <dl class="features">
        <div><dt>Hides where you are</dt><dd>Over Tor, neither side learns the other's IP address. Bridges help where Tor is blocked, and I2P offers a second way.</dd></div>
        <div><dt>Works without internet</dt><dd>Phones on the same Wi-Fi network, or within a few metres over Bluetooth, can talk directly.</dd></div>
        <div><dt>Encrypts with two methods at once</dt><dd>X25519 and the post-quantum ML-KEM-768 work together. An attacker has to break both to read a message.</dd></div>
        <div><dt>Changes keys all the time</dt><dd>A Double Ratchet gives every message its own key, so a copied key does not open the rest of the conversation.</dd></div>
        <div><dt>Sends files of any kind</dt><dd>Up to 100 MB, encrypted, and resumed if the connection drops. The place and other hidden details are removed from pictures first.</dd></div>
        <div><dt>Calls with voice and video</dt><dd>Straight to the other phone, over Tor too. You can change your voice, and faces are covered as they are filmed.</dd></div>
        <div><dt>Lets you check who it is</dt><dd>You add people with a QR code that contains a fingerprint of their keys. A safety number, the same on both phones, confirms that nobody is in between.</dd></div>
        <div><dt>Keeps strangers at the door</dt><dd>New people send a request and learn nothing until you accept. Let in only those you invited, if you prefer, and block anyone for good.</dd></div>
        <div><dt>Keeps your profile yours</dt><dd>Export it to an encrypted file and carry on after a reinstall or on a new phone, with the same contacts and address.</dd></div>
        <div><dt>Goes direct if you ask</dt><dd>Direct connections are faster but reveal your IP address. They are off until you allow them, contact by contact.</dd></div>
        <div><dt>Passes from hand to hand</dt><dd>Where the site is blocked, a friend's phone can send you the app without internet, with Quick Share or Bluetooth.</dd></div>
        <div><dt>Keeps quiet</dt><dd>Notifications only say that a message has arrived, unless you choose to show names and text.</dd></div>
      </dl>
    </section>

    <section class="steps-band">
      <div class="wide">
        <h2>Three steps to the first message</h2>
        <ol class="steps">
          <li><strong>Choose a name.</strong> The app makes your keys and your own onion address on the phone.</li>
          <li><strong>Share your code.</strong> The other person scans it, and you accept their request. Nobody can write to you before that.</li>
          <li><strong>Write.</strong> The app picks a connection that works, encrypts the message and delivers it.</li>
        </ol>
        <p><a href="architecture.html">Follow a message in detail</a></p>
      </div>
    </section>

    <section class="wide">
      <h2>Questions</h2>
      <div class="faq">
        <details open><summary>Do both phones have to be online?</summary><p>Yes, at the same time, because no server keeps the message. Connecting through Tor can take from a few seconds to a couple of minutes. The app stays connected in the background, which uses some battery.</p></details>
        <details><summary>Why do messages arrive late when the screen is off?</summary><p>Your phone has probably put the app to sleep to save battery. Open Settings, “Running in the background”, and allow the app to stay awake. On Samsung phones, also add it to the apps that never sleep, under the background usage limits in the battery settings.</p></details>
        <details><summary>Do I need another app for Tor or I2P?</summary><p>No. Both are built in. Where Tor is blocked, choose automatic bridges in the settings: the app asks the Tor Project which ones work in your country, and tells you on the chat list when Tor cannot connect. You can also pick obfs4 or Snowflake, or enter your own.</p></details>
        <details><summary>Can I download it?</summary><p>Yes, as an experimental beta for Android 8.0 or later. The <a href="download.html">download page</a> explains how to install it, and the <a href="roadmap.html">roadmap</a> lists what is missing. The app is free software under the GNU General Public License, version 3.</p></details>
        <details><summary>Can I rely on it if secrecy is vital?</summary><p>No. Nobody independent has reviewed it so far. The <a href="security.html">security page</a> says what is protected and what is not.</p></details>
      </div>
    </section>
"""

APP = f"""
    <div class="page-head"><h1>The app, screen by screen</h1>
    <p class="lead">These are real screens from the current version, taken on an Android emulator with made-up people.</p></div>{gallery()}
"""

DOWNLOAD = f"""
    <h1>Download the beta</h1>
    <p class="lead">Version {VERSION} for Android 8.0 or later, about {APK_SIZE}. Both people need the app.</p>
    {WARNING}
    <p class="actions"><a class="button" href="{APK}">Download the APK</a> <a class="button" href="{PLAY}">Get it on Google Play</a> <a href="{RELEASE}">Release notes</a> <a href="{REPOSITORY}">Source code</a></p>
    <h2>Which one to choose</h2>
    <p>The APK is always the newest version, and needs neither Google Play nor a Google account. On Google Play the app is in open testing: it installs and updates like any other app, but new versions arrive there later, after Google's review, and Google knows that you installed it. Both are signed with the same certificate, so you can change from one to the other without losing your data, as long as the new one is not older.</p>
    <h2>Install the APK</h2>
    <ol>
      <li><strong>Download the file on your phone.</strong> Open this page there and tap “Download the APK”. The file comes from GitHub. Your browser may warn about this type of file. Below you can read how to check it.</li>
      <li><strong>Open it</strong> from the notification or from the Downloads folder.</li>
      <li><strong>Allow the installation.</strong> The file does not come from the Play Store, so Android asks whether your browser or file manager may install apps. Switch that on in the settings it opens, then go back. You can switch it off again afterwards.</li>
      <li><strong>If Android warns that the developer is not verified</strong>, it may first want you to change a setting and wait a day. Follow what it says on the screen.</li>
      <li><strong>Open Onion Messenger and create a profile.</strong> Follow the screen about running in the background, or messages will arrive late. On Samsung phones, also add the app to those that never sleep.</li>
    </ol>
    <h2>Keep it up to date</h2>
    <p>Installed from the APK, the app does not update itself. In Settings, “New versions” can look for them once a day over Tor and tell you, without downloading anything; otherwise look at the <a href="{REPOSITORY}/releases">releases page</a> now and then. A new version installs over the old one and keeps your data. Export your profile from time to time all the same.</p>
    <h2>Check the file</h2>
    <p>The SHA-256 of the file you downloaded should be:</p>
    <p><code class="hash">{APK_SHA256}</code></p>
    <p>All our versions are signed with the same certificate. Its SHA-256 is:</p>
    <p><code class="hash">{CERTIFICATE_SHA256}</code></p>
    <p>Android refuses an update that is signed with another one.</p>
    <h2>Get it from someone who has it</h2>
    <p>Where this site or GitHub is blocked, someone who already has the app can pass it on without internet: in Settings, “Share the app” sends the installation file with Quick Share, Bluetooth or a chat. Accept it only from someone you trust, and compare the certificate above with the one their screen shows. Install it as described above, from step 2.</p>
    <h2>Tell us what happens</h2>
    <p>This version has been tried on two phones. If something does not work on yours, <a href="{REPOSITORY}/issues">open an issue</a> with the phone model and the Android version. Leave out contact codes, names and messages, because everyone can read it. For vulnerabilities, use the address on the <a href="contact.html">contact page</a>.</p>
"""

ARCHITECTURE = """
    <h1>How it works</h1>
    <p class="lead">The app is built in layers. Only the lowest one knows about the network, so other networks can be added without changing encryption, contacts or the interface.</p>
    <div class="scroll"><table>
      <thead><tr><th>Layer</th><th>What it does</th></tr></thead>
      <tbody>
        <tr><td>Interface</td><td>Profile, contacts, QR codes and chat</td></tr>
        <tr><td>Messenger</td><td>Queues, encrypts, sends, retries, receives and stores messages and files</td></tr>
        <tr><td>Encryption</td><td>Identity keys, encrypted connections, and a Double Ratchet session with each contact</td></tr>
        <tr><td>Transport</td><td>Moves bytes between two devices: Tor, I2P, Wi-Fi, Bluetooth or direct IP</td></tr>
      </tbody>
    </table></div>
    <h2>Connections</h2>
    <p>Only Tor is on at first. When several connections reach a contact, the app tries them in this order.</p>
    <div class="scroll"><table>
      <thead><tr><th>Connection</th><th>Where it works</th><th>What others can see</th></tr></thead>
      <tbody>
        <tr><td>Wi-Fi</td><td>On the same network, even without internet</td><td>Others on the network see that you use the app</td></tr>
        <tr><td>Bluetooth</td><td>Within a few metres, on Android 10 or later</td><td>People nearby see that someone uses the app</td></tr>
        <tr><td>Direct IP</td><td>If at least one side can be reached from the internet</td><td>Your contact and the networks in between see both IP addresses</td></tr>
        <tr><td>Tor</td><td>Anywhere with internet</td><td>Your network sees that you use Tor</td></tr>
        <tr><td>I2P</td><td>Anywhere with internet</td><td>Your network and the I2P routers you connect to see that you use I2P</td></tr>
      </tbody>
    </table></div>
    <p>Where Tor is blocked, the app can use bridges. With automatic bridges it asks the Tor Project's Moat service, as Tor Browser does, which bridges work in your country: obfs4, Snowflake, WebTunnel or meek. The request is disguised as a visit to a site on a content delivery network, and encrypted all the way to the Tor Project. If a kind of bridge does not connect within a few minutes, the app tries the next. Built-in obfs4 and Snowflake bridges and your own bridge lines work too. If no bridge answers it waits, and never connects to Tor without one.</p>
    <p>I2P needs no other app: its router runs inside this one. It does not publish your IP address in the I2P directory, and carries no traffic for others.</p>
    <h2>Contact codes</h2>
    <p>A contact code holds a name, a list of typed addresses such as <code>tor:….onion</code>, and a SHA-256 fingerprint of both public keys. The ML-KEM key alone is over a kilobyte, which makes for an awkward QR code, so the keys are downloaded on first contact and checked against the fingerprint before use.</p>
    <h2>Contact requests</h2>
    <p>Whoever adds your code sends you a request with their name, their addresses, their keys and, if they like, a short message. It is encrypted to you and proves that the keys are theirs. Your phone confirms that it has arrived, and gives the same answer whether the request is kept, ignored or blocked.</p>
    <p>One sender can ask three times a day, and all together ten times an hour, with at most thirty waiting. An invitation is a code with a random token that passes these limits once, within 24 hours. You can switch off requests without an invitation.</p>
    <h2>Sending a message</h2>
    <ol>
      <li>The message is saved in an encrypted queue on the sender's phone.</li>
      <li>The app connects to the recipient over the first connection that works, and encrypts that connection with temporary keys.</li>
      <li>On first contact the app downloads the recipient's public keys and checks their fingerprint. The recipient proves that it holds the matching private keys before the sender says who they are.</li>
      <li>The message is encrypted with the next key of the session between the two, and sent. If there is no session yet, or one side has lost it, a new one starts here.</li>
      <li>The recipient's app decrypts it, stores it and confirms. Only then does it leave the queue.</li>
    </ol>
    <h2>Sending a file</h2>
    <p>The sender's phone makes an encrypted copy under a random key, and offers it in a message that holds the key, the name and the size. The recipient's app then fetches the file in blocks of 64 KiB and checks each one. If the connection drops, it continues with the next block missing. Text messages are delivered between the blocks.</p>
    <p>Files above a size you choose, and all files from unverified contacts, are only fetched when you ask for them. Both phones store files encrypted, and opening one decrypts it piece by piece, without writing it to disk.</p>
    <h2>When something changes or fails</h2>
    <p>When your own addresses or your picture change, your contacts are told in the same way. Your IP address only goes to contacts you allow.</p>
    <p>If any step fails, the app tries again, first after a few seconds and later every ten minutes. Messages from people you have not accepted are refused.</p>
"""

SECURITY = f"""
    <h1>Security model</h1>
    {WARNING}
    <h2>Encryption</h2>
    <p>Every connection is encrypted as a whole with temporary X25519 and ML-KEM-768 keys, which hides who is talking on networks that do not do so themselves. Inside it, the two people have a session that works like Signal's published Double Ratchet, written from scratch for this app:</p>
    <ul>
      <li><strong>Each message has its own AES-256-GCM key.</strong> Keys are made from the one before and then deleted, so a copied session does not open messages read earlier.</li>
      <li><strong>Each change of direction brings new keys.</strong> Whoever copied a session is locked out again after one exchange.</li>
      <li><strong>Both kinds of key every time.</strong> Where the specification uses X25519, this app mixes in ML-KEM-768 as well, to hold up against future quantum computers.</li>
    </ul>
    <p>A session starts with one-time keys that the recipient's phone makes on the spot, together with the long-term keys of both sides. Each file is encrypted with a random key of its own, which travels inside a message.</p>
    <h2>What is protected</h2>
    <ul>
      <li>Over Tor or I2P, someone watching your network sees that you use it, but not who you talk to or what you say.</li>
      <li>Recorded messages stay unreadable unless both X25519 and ML-KEM-768 are broken, even if the phone's long-term keys are stolen later.</li>
      <li>A stranger who has your code can only send a request, and learns nothing until you accept it. They cannot pass for one of your contacts, whose keys they do not have.</li>
      <li>Files and pictures from contacts you have not verified are never downloaded or shown unless you ask.</li>
      <li>Keys, contacts, pictures, settings and messages are encrypted on the phone twice: under a key held by the Android Keystore, and under a data key that an optional app password protects with Argon2id. After “Lock now” or a restart, nothing can be read without the password.</li>
      <li>An optional emergency PIN, typed instead of the password, erases everything in the app at once and leaves it looking newly installed. So can too many wrong passwords in a row, if you choose a limit.</li>
      <li>A panic tile in the quick settings, and panic apps such as Ripple, close and lock the app at once, or, if you choose, disguise it or erase everything. So can not opening the app for the days you choose, after sending a message you wrote in advance to chosen contacts.</li>
      <li>A cover profile, with its own contacts, opens with a second password, for when you are made to open the app.</li>
      <li>Disguised as a calculator, notes or weather app, the app works as one, and opens only for the right code typed in the right place.</li>
      <li>The keyboard is asked not to learn from what you type in the app, so that your words do not end up in its dictionary or its maker's cloud.</li>
      <li>Screenshots and the preview in recent apps are blocked, and the app can appear on the home screen as a calculator, notes or weather app.</li>
      <li>Messages can disappear from both phones after a time agreed for each chat, and chats can be hidden under a code. The app never tells whether a code is right.</li>
      <li>The app warns when a contact starts a new session while the old one was still in use, which can mean that someone else has their keys.</li>
      <li>The place, the time, the device and other hidden details are removed from pictures before they are sent. If that fails, the picture is not sent.</li>
      <li>Pictures can be taken in the app, without passing through the gallery, and faces are found and covered on the phone before sending; anything else can be covered by hand.</li>
      <li>Videos as phones record them (MP4, MOV, 3GP) lose the place, the device and the dates too, and tracks such as GPS are dropped. If a video cannot be cleaned, the app asks before sending it as it is.</li>
      <li>Received files are never opened in another app by themselves. Only pictures are shown, small, in the chat.</li>
      <li>Notifications only say that a message has arrived, unless you choose to show names and text.</li>
      <li>An exported profile is encrypted with AES-256-GCM under a key derived from your password with Argon2id, which makes guessing slow.</li>
    </ul>
    <h2>What is not protected yet</h2>
    <ul>
      <li><strong>Stolen long-term keys.</strong> The ratchet recovers from a copied session, not from this: whoever has a phone's long-term keys can start new sessions in its owner's name until the profile is replaced. The app warns when that happens while an old session was in use, but cannot tell a thief from a new installation.</li>
      <li><strong>Hidden details in other files.</strong> Other videos, PDFs, GIFs and documents are sent as they are. The app says so before sending.</li>
      <li><strong>Files you open or save.</strong> The app you open a file with can keep it, and a saved copy is not encrypted.</li>
      <li><strong>Requests can be flooded.</strong> Someone with your code can make up any number of senders and use up the limits, which keeps others from asking. Switch open requests off and give out invitations if that happens.</li>
      <li><strong>Pictures from verified contacts are decoded when they arrive.</strong> A flaw in Android's picture decoder could be used against you by a contact. Setting automatic downloads to “Never” lets you decide for each file.</li>
      <li><strong>Names and pictures can be imitated.</strong> A contact can change theirs at any time, even to those of someone else you know. The key fingerprint cannot be copied, and a name you give a contact yourself stays.</li>
      <li><strong>Your message history.</strong> Conversations stay on the phone until you remove the contact, unless messages are set to disappear. While the app runs behind its lock screen, its key is in memory, so someone who can read the phone's memory can read them. Only “Lock now” or a restart removes the key.</li>
      <li><strong>A disguised app is not invisible.</strong> The system settings still list it under its real name, and the emergency PIN does nothing against a copy taken before.</li>
      <li><strong>Other connections reveal more than Tor.</strong> Wi-Fi and Bluetooth show people nearby that the app is in use. Direct connections show your IP address to your contact and to network operators. Use only Tor if that is a risk for you.</li>
      <li><strong>Sender authentication is not post-quantum.</strong> A future quantum computer could forge messages.</li>
      <li><strong>Your online status is visible</strong> to anyone who knows your onion or I2P address.</li>
      <li><strong>Message length and timing are only partly hidden.</strong> Padding hides the exact length, but not whether a message is long or when it was sent.</li>
      <li><strong>The key of your Tor address is stored without that extra encryption</strong>, because Tor has to read it. Android keeps it away from other apps. Whoever gets it can take over your address, but cannot read your messages or pass for you.</li>
      <li><strong>An exported profile is only as safe as its password.</strong> Anyone with the file and the password can read it and act as you.</li>
      <li><strong>A compromised phone</strong> can reveal everything the app can show.</li>
      <li><strong>An app passed on by hand</strong> can be a changed copy if it does not come straight from a phone you trust. Compare its certificate with the one on the download page.</li>
    </ul>
    <h2>Adding contacts safely</h2>
    <p>A contact counts as unverified until you have checked who is behind the keys. Scan the code directly from their phone when you are together, or compare the safety number in person or on a call: someone who can replace a code in transit can replace the person behind it.</p>
    <p>If you later scan a code with other keys, or add someone who uses the address of a verified contact, the app warns you and the contact becomes unverified again.</p>
"""

ROADMAP = """
    <h1>Roadmap</h1>
    <p class="lead">These are intentions, not promises, and there are no dates. Security work comes first.</p>
    <h2>Working now</h2>
    <ul>
      <li>One-to-one text messages with an offline queue</li>
      <li>Sending files of up to 100 MB, with hidden details removed from pictures</li>
      <li>Small previews of received pictures in the chat</li>
      <li>A Double Ratchet with X25519 and ML-KEM-768</li>
      <li>Connections over Tor, I2P, local Wi-Fi, Bluetooth and, if allowed, direct IP. All but direct IP have worked between two real phones</li>
      <li>Tor bridges: automatic from the Tor Project, obfs4, Snowflake, WebTunnel, meek and your own, with a hint when Tor cannot connect</li>
      <li>App password, emergency PIN, blocked screenshots and a disguised app icon</li>
      <li>Disappearing messages, hidden chats and emoji</li>
      <li>Passing the app on without internet, with the fingerprints to compare</li>
      <li>Cleaned videos, an incognito keyboard, erasing after wrong passwords, passing on bridges, and an optional notice of new versions over Tor</li>
      <li>A camera inside the app, and covering faces and other parts of pictures before sending</li>
      <li>A panic tile and panic apps, erasing after days unopened, a cover profile, and disguises that work as a calculator, notes or weather app</li>
      <li>Voice messages with a changed voice, answers, deleting for everyone, personal notes, and emoji over faces</li>
      <li>Smaller pictures, videos and voice messages, a setting to save data, a connection check and a safety guide in the app</li>
      <li>Recording videos inside the app, and covering faces in videos before sending</li>
      <li>A smallest level for slow, blocked or costly connections, at about 1 MB a minute of video</li>
      <li>Voice calls over Tor and the other connections, with a changed voice if wanted</li>
      <li>Video calls with faces covered as they are filmed</li>
      <li>Interface in eleven languages</li>
      <li>Renaming and removing contacts</li>
      <li>Notifications for new messages</li>
      <li>Profile pictures</li>
      <li>Encrypted export and import of a profile</li>
      <li>Contact codes with QR display and scanning</li>
      <li>Contact requests, invitations that work once, and verified contacts</li>
    </ul>
    <h2>Before anyone should rely on it</h2>
    <ul>
      <li>A way to replace stolen keys</li>
      <li>Tests on more phones and over longer times</li>
      <li>Review of the translations by native speakers</li>
      <li>An independent security audit</li>
    </ul>
    <h2>Later</h2>
    <ul>
      <li>Group conversations</li>
      <li>Messages that wait for an offline contact on an optional server</li>
      <li>Smaller downloads for each kind of phone</li>
    </ul>
"""

CONTACT = """
    <h1>Contact and legal</h1>
    <h2>Company</h2>
    <address>
      Onion Search Engine LLC<br>
      244 Madison Avenue #1031<br>
      New York, NY 10016<br>
      United States
    </address>
    <h2>General and legal inquiries</h2>
    <p><a href="mailto:info@onionsearchengine.com">info@onionsearchengine.com</a></p>
    <h2>Reporting a vulnerability</h2>
    <p>Please write to the same address and do not publish the details before there has been time for a fix. Say what an attacker can do, how to reproduce it and which version you tested. There is no PGP key yet: if the details are sensitive, ask for an encrypted way to send them first.</p>
    <h2>Your messages</h2>
    <p>The app has no server of ours and no account. Messages, files and contacts do not pass through the company, which therefore cannot read, recover or delete them.</p>
    <h2>Licence</h2>
    <p>Onion Messenger is free software under the GNU General Public License, version 3. As the licence states, it comes without any warranty. The <a href="https://github.com/Onion-Search-Engine/onionmessenger">source code</a> is on GitHub, with the licences of the software it contains.</p>
"""

# The same text as PRIVACY.md. Change both.
PRIVACY = """
    <h1>Privacy policy</h1>
    <p class="lead">The app has no server of ours and no account, and it sends us nothing. There are no statistics, advertisements, trackers or automatic crash reports.</p>
    <p>For the Onion Messenger app for Android and its website, onionmessenger.org. Last changed on 18 December 2026, for version 0.20.0.</p>
    <h2>What stays on your phone</h2>
    <p>Your name, picture, keys, contacts, messages, files and settings are stored on your phone only. The app encrypts them, apart from the key of your Tor address, the caches of Tor and I2P and the chosen language, which other apps cannot read. If you set an app password, the encryption also depends on it. Android's own backup is switched off for this app. The emergency PIN, if you set one, erases all of it, as do too many wrong passwords in a row, the panic button or not opening the app for the days you chose, if you choose so. A cover profile is stored the same way, apart from your own. Notes in the disguised notes app and the city of the disguised weather app are encrypted with the phone's Keystore only, as they are shown before the password; the weather app asks no one, and its values are made up. Messages set to disappear are deleted from your phone when their time is up, and from your contact's phone by their app.</p>
    <p>Removing a contact deletes the conversation from your phone. Uninstalling the app deletes everything. Profiles you exported and files you saved elsewhere stay where you put them.</p>
    <p>Pictures, videos and voice messages are made smaller on your phone before they are sent, unless you choose to send the original. A video being made smaller is kept unencrypted, readable by the app only, for as long as that takes, and deleted right after, or at the next start if the app was stopped meanwhile. The same goes for a video recorded with the app's camera: it is never saved to the gallery, and it is deleted once sent or dropped. Faces in videos are looked for and covered on your phone only. The connection check and the safety guide use only what is on your phone: the check reads what Android already knows about the network, the battery settings and the clock, and sends nothing.</p>
    <h2>What others receive</h2>
    <ul>
      <li><strong>Your contacts</strong> receive your name, your picture if you chose one, your addresses, your public keys and what you send them. They keep their copy. Neither you nor we can delete it.</li>
      <li><strong>Someone whose code you add</strong> receives a request with your name, addresses, public keys and the message you write with it, even if they do not accept. You only learn if they accept.</li>
      <li><strong>The networks you use</strong> carry encrypted data. Over Tor or I2P, your internet provider can see that you use that network, but not who you talk to. The volunteers who run these networks and the bridges are independent of us. On its first start, I2P downloads a list of routers from its public servers.</li>
      <li><strong>With automatic bridges</strong>, the app asks the Tor Project's bridge service which bridges work in your country, every few days or when none connects, and with any bridge it fetches a fresh copy of the public bridges once a week. The request goes through a content delivery network, which sees your IP address but not the content. The Tor Project sees your IP address and the kinds of bridge the app can use, and nothing about you or your contacts.</li>
      <li><strong>If you switch on the look for new versions</strong>, which is off at first, the app asks GitHub once a day through Tor which versions have been published. GitHub sees a request from the Tor network, not your IP address. Nothing is downloaded.</li>
      <li><strong>If you pass on your bridges</strong>, the person or app you give them to receives the bridge lines.</li>
      <li><strong>On Wi-Fi and Bluetooth</strong>, people nearby can see that someone uses the app.</li>
      <li><strong>With direct connections</strong>, which are off until you allow them for a contact, that contact and the networks in between see your IP address.</li>
      <li><strong>Apps you open a file with</strong> receive that file.</li>
    </ul>
    <h2>Permissions</h2>
    <ul>
      <li><strong>Microphone:</strong> only while you record a voice message or are in a call. The recording stays in memory, is changed if you chose another voice, and only what you send is stored, encrypted like any file you send. The sound of a call is sent as it is spoken, encrypted, and never stored; the chat keeps only when the call was and how long it lasted. During a call Android shows that the microphone is in use, so that it keeps working with the screen off.</li>
      <li><strong>Camera:</strong> to scan contact codes, and to take pictures in a chat when you ask. They stay in memory until you send them, are then stored encrypted like any file you send, and never go to the gallery. In a call, only after you turn the camera on, and only while the app is on the screen: the pictures are covered as you chose, sent as they are filmed, encrypted, and never stored.</li>
      <li><strong>Bluetooth</strong>, and on Android 11 and older <strong>location</strong>, which those versions require for finding Bluetooth devices: only if you switch Bluetooth on. The app does not determine your location.</li>
      <li><strong>Notifications:</strong> to tell you about new messages and calls. A ringing call may be shown over the lock screen, without the caller's name, until it is answered or ends.</li>
      <li><strong>Starting with the phone:</strong> only to keep checking whether the app has gone unopened for the days you chose. Without that choice it does nothing.</li>
      <li><strong>Network and background use:</strong> to send and receive messages. The app asks before it is exempted from battery optimisation, and works without that, though messages may then arrive late.</li>
    </ul>
    <h2>The website</h2>
    <p>The website runs no scripts of its own, sets no cookies and loads nothing from other sites. It is delivered by Cloudflare, which receives the IP address of visitors and the pages they ask for, and passes them on to our server. If Cloudflare suspects an attack, it may show a check of its own, with a script and a cookie.</p>
    <p>Downloads and the source code are on GitHub, which receives the same kind of data when you open its pages. So does Google if you follow the link to Google Play, and if you install the app from there it knows that you did.</p>
    <h2>If you write to us</h2>
    <p>We receive your email address and what you write, and use them to answer you.</p>
    <h2>Contact</h2>
    <p>Onion Search Engine LLC, 244 Madison Avenue #1031, New York, NY 10016, United States. The email address is on the <a href="contact.html">contact page</a>.</p>
"""


def in_sections(body):
    """Each heading beside its text, so that wide screens are used and lines stay readable."""
    head, *rest = re.split(r"(?=    <h2>)", body.strip("\n"))
    parts = [f'    <div class="page-head">{head.strip()}</div>']
    for part in rest:
        heading, text = part.split("</h2>", 1)
        parts.append(f'    <section class="split">\n{heading}</h2>\n      <div>{text.rstrip()}\n      </div>\n    </section>')
    return "\n".join(parts) + "\n"


PAGES = {
    "index.html": ("Onion Messenger: private peer-to-peer messenger over Tor",
                   "A private messenger for Android without servers, accounts or phone numbers. Encrypted messages and files go from phone to phone over Tor, I2P or Bluetooth.", INDEX),
    "download.html": ("Download the beta for Android | Onion Messenger",
                      "Download the Onion Messenger beta for Android 8.0 or later, install it, and check the file with its SHA-256 and signing certificate.", in_sections(DOWNLOAD)),
    "app.html": ("Screenshots and features | Onion Messenger for Android",
                 "See Onion Messenger for Android: chats, file sending, contact QR codes, Tor and I2P connections, encrypted backup and eleven languages.", APP),
    "architecture.html": ("How peer-to-peer messaging over Tor works | Onion Messenger",
                          "How Onion Messenger delivers messages and files between two phones without a server, over Tor, I2P, Wi-Fi, Bluetooth or direct IP.", in_sections(ARCHITECTURE)),
    "security.html": ("Security: Double Ratchet with ML-KEM-768 | Onion Messenger",
                      "What Onion Messenger protects and what it does not: Double Ratchet, X25519 with post-quantum ML-KEM-768, encrypted storage and known limits.", in_sections(SECURITY)),
    "roadmap.html": ("Roadmap | Onion Messenger",
                     "What works in Onion Messenger today, what has to happen before anyone relies on it, and what is planned for later.", in_sections(ROADMAP)),
    "contact.html": ("Contact and legal | Onion Messenger",
                     "Contact Onion Search Engine LLC, the company behind Onion Messenger, or report a vulnerability.", in_sections(CONTACT)),
    "privacy.html": ("Privacy policy | Onion Messenger",
                     "Onion Messenger has no server, no account and no trackers. What stays on your phone, what others receive and what each permission is for.", in_sections(PRIVACY)),
}


def structured_data():
    """Facts for search engines, in a block that browsers do not run."""
    address = {"@type": "PostalAddress", "streetAddress": "244 Madison Avenue #1031", "addressLocality": "New York",
               "addressRegion": "NY", "postalCode": "10016", "addressCountry": "US"}
    data = {"@context": "https://schema.org", "@type": "SoftwareApplication", "name": "Onion Messenger",
            "applicationCategory": "CommunicationApplication", "operatingSystem": "Android 8.0 or later",
            "description": PAGES["index.html"][1], "license": "https://www.gnu.org/licenses/gpl-3.0.html",
            "publisher": {"@type": "Organization", "name": COMPANY, "address": address}}
    if BASE:
        data |= {"url": BASE, "image": BASE + "social.png", "screenshot": BASE + "screenshots/chat.webp"}
    return f'  <script type="application/ld+json">{json.dumps(data)}</script>\n'


def page(file, title, description, body):
    links = "\n".join(
        f'        <a href="{target}"{" aria-current=\"page\"" if target == file else ""}>{label}</a>' for target, label in NAV)
    extra = ""
    if BASE:
        url = BASE + ("" if file == "index.html" else file)
        extra = (f'  <link rel="canonical" href="{url}">\n  <meta property="og:url" content="{url}">\n'
                 f'  <meta property="og:image" content="{BASE}social.png">\n'
                 '  <meta property="og:image:width" content="1200">\n  <meta property="og:image:height" content="630">\n'
                 '  <meta name="twitter:card" content="summary_large_image">\n')
    if file == "index.html":
        extra += structured_data()
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>{title}</title>
  <meta name="description" content="{description}">
  <meta name="theme-color" content="#16132a">
  <meta property="og:type" content="website">
  <meta property="og:site_name" content="Onion Messenger">
  <meta property="og:title" content="{title}">
  <meta property="og:description" content="{description}">
{extra}  <link rel="icon" href="icon.png" type="image/png">
  <link rel="apple-touch-icon" href="icon.png">
  <link rel="stylesheet" href="style.css">
</head>
<body>
  <a class="skip" href="#content">Skip to content</a>
  <header>
    <div class="bar">
      <a class="brand" href="index.html"><img src="icon.webp" alt="" width="44" height="44">Onion Messenger</a>
      <nav aria-label="Main">
{links}
      </nav>
    </div>
  </header>
  <main id="content">{body}  </main>
  <footer>
    <div class="bar">
      <p><strong>Onion Messenger</strong><br>Free software under the GPL, version 3: <a href="{REPOSITORY}">source code</a>.<br>Not affiliated with the Tor Project.</p>
      <p>{COMPANY}<br>244 Madison Avenue #1031<br>New York, NY 10016, United States</p>
      <p><a href="contact.html">Contact and legal</a> · <a href="privacy.html">Privacy policy</a><br>This site runs no scripts, sets no cookies and loads nothing from elsewhere.</p>
    </div>
  </footer>
</body>
</html>
"""


def small_pictures():
    if not shutil.which("cwebp"):
        sys.exit("cwebp is missing: brew install webp")
    for source in [OUT / "logo.png", OUT / "icon.png", *sorted((OUT / "screenshots").glob("*.png"))]:
        target = source.with_suffix(".webp")
        if not target.exists() or target.stat().st_mtime < source.stat().st_mtime:
            size = ["-resize", "96", "96"] if source.name == "icon.png" else []
            subprocess.run(["cwebp", "-quiet", "-q", "84", *size, source, "-o", target], check=True)


small_pictures()
for file, (title, description, body) in PAGES.items():
    (OUT / file).write_text(page(file, title, description, body))
# Shown by the web server at any address, so its links have to start from the top of the site.
missing = page("404.html", "Page not found | Onion Messenger", "This page does not exist.",
               '\n    <div class="page-head"><h1>Page not found</h1>\n'
               '    <p class="lead">There is nothing at this address. Go to the <a href="index.html">overview</a> '
               'or the <a href="download.html">download page</a>.</p></div>\n')
(OUT / "404.html").write_text(missing.replace("<head>", '<head>\n  <base href="/">\n  <meta name="robots" content="noindex">', 1))
if BASE:
    urls = "".join(f"  <url><loc>{BASE}{'' if file == 'index.html' else file}</loc></url>\n" for file in PAGES)
    (OUT / "sitemap.xml").write_text(
        f'<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n{urls}</urlset>\n')
    (OUT / "robots.txt").write_text(f"User-agent: *\nAllow: /\n\nSitemap: {BASE}sitemap.xml\n")
