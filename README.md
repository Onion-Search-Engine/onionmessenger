<img src="branding/logo.png" alt="Onion Messenger logo" width="160">

# Onion Messenger

A peer-to-peer messenger for Android. Messages travel directly between two devices, over Tor by
default and optionally over I2P, local Wi-Fi, Bluetooth or a direct internet connection, with hybrid
post-quantum encryption and a Double Ratchet on top. It sends text and files. There is no account and
no server.

> [!WARNING]
> **This is an experimental, unaudited beta.** Nobody has independently reviewed its design or its code. That
> includes the Double Ratchet, which was written for this project and differs from the published
> specification. Do not use it where your safety depends on secrecy.

## Download

The APK is on the [releases page](https://github.com/Onion-Search-Engine/onionmessenger/releases), with
instructions. It needs Android 8.0 or later. Updates are not automatic. Releases are signed with the
certificate that has this SHA-256 fingerprint:

```
5d3c7677d043073d7c15a943c4e63682c9e7b9990921f153da6a19f844666d20
```

Someone who already has the app can pass it on without internet: *Settings → Share the app* sends its
own installation file through Android's share menu (Quick Share, Bluetooth, a chat), and shows the
fingerprint above and the file's SHA-256 for the receiver to compare. The same screen has a QR code of
the website's download page. Accept the file only from someone you trust; Android refuses later updates
signed with another certificate.

*Settings → New versions* can look for new versions once a day, if switched on. The app then asks the
GitHub API through Tor for the list of releases, with a generic user agent, and shows a notification
when there is a newer one. Nothing is downloaded or installed: the screen shows the file's SHA-256 from
the release notes and warns if the notes name another signing certificate than the app's own.

## How it works

1. Creating a profile generates an X25519 and an ML-KEM-768 key pair, encrypted on disk under an
   Android Keystore key.
2. The app runs its own Tor daemon and publishes a v3 onion service. That is your address.
3. You share a contact code, as a QR code or as text. It holds your name, your addresses and a
   fingerprint of your public keys.
4. One person adds the other's code, and the other accepts the request, or both add each other. On first
   contact the apps exchange their full keys over the transport and refuse them unless they match the
   fingerprint.
5. Each message is encrypted separately and sent straight to the recipient's device. If they are
   offline it waits in a queue on your device and is retried.

<p>
  <img src="website/screenshots/chats.png" alt="List of chats" width="200">
  <img src="website/screenshots/chat.png" alt="A conversation" width="200">
  <img src="website/screenshots/connections.png" alt="Connection settings" width="200">
  <img src="website/screenshots/profile.png" alt="Profile" width="200">
</p>

## Files

The paper clip in a chat sends any file of up to 100 MB, over whichever connection is in use. The
recipient's app downloads files of up to 10 MB by itself if they come from a *verified* contact. Larger
ones, and all files from unverified contacts, wait until the recipient taps *Download*. The limit can be
changed in the settings. An interrupted download goes on where it
stopped, and text messages are delivered between its parts.

- **Pictures, videos and voice are made smaller**, on the phone, as chosen under Settings, *Data and
  downloads*. *Normal*, the default, draws pictures anew at up to 1600 pixels as WebP (quality 75),
  encodes videos anew at 480p in H.264 at about 600 kbit/s with mono AAC at 64 kbit/s, and voice in Opus
  at 16 kbit/s. *Save data* uses 1024 pixels (quality 60), 360p at 15 frames a second with about
  250 + 32 kbit/s, about 2 MB a minute, and Opus at 8 kbit/s. *Smallest*, for slow, blocked or costly
  connections, uses 800 pixels (quality 50), 240p at 12 frames a second with about 110 + 24 kbit/s,
  about 1 MB a minute, and Opus at 6 kbit/s, the lowest Opus allows. With either, a metered network
  downloads nothing without asking. *Original* sends pictures and videos as they are, only cleaned as
  below, and voice at 24 kbit/s. Videos are asked for at a constant bit rate, which phones keep to; at a
  variable one, Android 13 and later hold a minimum quality of their own and may send twice the bytes.
  Phones that cannot keep a constant rate use the variable one. Except at *Original*, pauses of more
  than 0.7 seconds in a voice message are shortened to 0.7 seconds, with a short fade where it is cut;
  a pause counts only if it is quiet compared with the message itself. The send dialog offers every
  level for a single picture or video, starting from the setting, and shows how large a video will
  roughly become. Videos are
  encoded by the phone's own encoders through AndroidX Media3 Transformer, with no codec in the app, in
  a temporary file that only the app can read and that is deleted at once; the result is cleaned as
  below. If the phone cannot do it, the app asks before sending the original. Pictures drawn anew carry
  nothing but the image. WebP is shown by every version of the app; *Save a copy* turns it into JPEG,
  which more apps open.
- **Pictures are cleaned first.** Place, time, device, previews and comments are removed from JPEG,
  PNG and WebP files without touching the image. HEIC and AVIF pictures are converted to JPEG, which
  needs Android 9. A picture that cannot be cleaned is not sent.
- **The camera button** next to the paper clip takes a picture inside the app (with CameraX). It stays in
  memory until it is sent and never reaches the gallery. Before it is sent, and also for a picture
  chosen with the paper clip (*Cover faces*), faces are looked for with Android's own `FaceDetector`,
  on the phone and without Google services, and covered. Anything else can be covered by dragging over
  it, and a cover is removed by tapping it. A cover is black, a blur that keeps only a few blocks of
  average colour, from which the face cannot be recovered, or an emoji drawn larger than the face over
  such a blur. The picture is then sent as shown, drawn anew
  at the chosen size as `picture.webp` (`picture.jpg` with *Original*), without hidden details. The detector finds faces turned towards the camera;
  faces in profile, small or far away may be missed, and the screen says so.
- **The camera also records videos**, with or without sound, for up to five minutes, into a file only
  the app can read (`no_backup/recording`), never the gallery. It is deleted once the video is sent or
  dropped, or at the next start. *Cover faces* works on videos as well, recorded or chosen: the video is
  looked through a frame every quarter of a second with the same detector, faces are followed between
  two looks and covered about 30% larger than found, a face seen only once stays covered until the next
  look, and areas can be marked by hand for the whole video or everything but one area blurred. A
  slider shows any moment as it will be sent. The cover is drawn by an OpenGL effect in Media3 while the
  video is encoded anew (`FaceCoverEffect`), so the pixels of a covered face are gone from the file;
  the same effect takes any frame source, so a live picture can use it later. If covering fails, the
  video is not sent.
- **Videos are cleaned too**, if they are MP4, MOV, 3GP or M4V, as phones record them. Such a file is a
  series of boxes, with an index that points into the picture and sound by position. Boxes holding the
  place, the device, titles and other details are turned into empty boxes of the same size, the dates
  in the headers are set to zero, tracks other than picture and sound (a GPS track, for example) are
  dropped from the index and their data overwritten with zeros, and anything appended after the last
  box is left out. Nothing moves, so picture and sound are untouched. If a video cannot be understood,
  the app says so and asks before sending it as it is. Details an encoder might write inside the
  picture data itself are not looked for.
- **Everything else is sent as it is**, including other videos, PDFs, GIFs and office documents, which
  may contain your name or a place. The app says so before sending.
- Files are stored encrypted. To open one, the app decrypts it piece by piece for the app you choose,
  without writing it to disk. That app may keep it, and *Save a copy* writes an unencrypted copy.
- **Voice messages** are recorded with the microphone button, up to five minutes, at 16 kHz into memory.
  Before sending, the voice can be changed on the phone (see *Voice disguise* below) and listened to;
  only the changed voice is encoded, as Opus in an Ogg stream (`voice.ogg`), put together in memory, at
  the bit rate of the chosen size, and sent like any file. The tags name no encoder or device. Android 8
  and 9 have no Opus encoder, so there it is AAC at 16 or 24 kbit/s in ADTS frames (`voice.aac`), as in
  0.17; both kinds play on every version from 0.18. It is played in the chat, decrypted as it plays, for your own messages and those of verified
  contacts.
- **Pictures from verified contacts are shown in the chat** once they are downloaded, if they are JPEG, PNG or WebP.
  The preview is made by Android's own decoder and kept in memory only. Other files show just their
  name. Nothing is opened in another app without asking first.
- The sender keeps the file until they delete it or the contact. Deleting it before the recipient has
  downloaded it withdraws it.

## Profile and backup

Under Settings, your profile holds an optional **picture**. It is scaled down, stripped of any hidden
data such as where a photo was taken, and sent encrypted to your contacts.

**Export profile** writes your keys, name, picture, contacts, settings, Tor and I2P addresses and, if
you want, messages to one file, encrypted with AES-256-GCM under a key derived from your password with
Argon2id. **Import profile** opens it after reinstalling the app or on another phone. Contacts do not
have to add you again.

- A forgotten password cannot be recovered. Anyone with the file and the password can act as you.
- Use a profile on one device at a time. If two are online, messages reach only one of them.
- Export again now and then: a file holds only what existed when it was made.
- Contact requests and blocks are included. Open invitations are not, so that restoring an old file
  cannot bring back one that was used or revoked.
- Sent and received files are not included. Received ones can be downloaded again if the sender still
  has them.
- The state of the Double Ratchet is left out on purpose: going back to an old state would use keys
  twice. After an import, the apps start new sessions by themselves.

### What is stored on the phone

| Data | Stored |
|------|--------|
| Private keys, ratchet sessions, the key of your I2P address, name, picture, contacts, requests, invitations, messages, settings | Encrypted twice with AES-256-GCM: under a random data key, and under an Android Keystore key |
| The data key | Without an app password, encrypted under the Keystore key only. With one, also under a key derived from the password with Argon2id (64 MiB, 3 passes) |
| Whether there is a password, the emergency PIN as an Argon2id hash, the cover profile's data key under the cover password, the lock, panic and not-opening options | Encrypted under the Keystore key, as they are needed before the password is entered |
| Personal notes | Like the messages; in a backup only if it includes the messages |
| Notes and city of the disguise screens | Encrypted under the Keystore key only, as they are shown before the password is entered |
| Sent and received files | Encrypted with AES-256-GCM, each under its own random key, which is stored with the message |
| A video while it is being made smaller | Readable by the app only, not encrypted, and deleted as soon as it is sent, or at the next start |
| Key and name of your Tor address | Readable by the app only, but not encrypted by it, because Tor needs the files |
| Cache and state of Tor and of the I2P router, chosen language | Readable by the app only, not encrypted by it |

## Lock and privacy

These settings are for a phone that someone else may take or look at.

- **App password.** Asked when the app starts and after a chosen time in the background: at once,
  or after 1, 5 or 30 minutes. It protects the data key described above, so without the password a
  copy of the phone's storage, even together with the Keystore key, opens nothing. While the app runs
  in the background, the key stays in memory so that messages keep arriving; the lock screen then only
  hides the app. *Lock now* closes the app and forgets the key: until the password is entered again,
  nothing can be read and no messages arrive, and the same holds after a restart of the phone. After
  five wrong attempts, each further one waits 30 seconds, doubling each time. A forgotten password
  cannot be recovered.
- **Emergency PIN.** Typed into the same field instead of the password, it erases everything at once:
  first the Keystore key, which makes all stored data unreadable even where flash memory keeps old
  copies, then all files of the app, Tor's onion service keys included, after stopping Tor. The app
  then shows the welcome screen, as after a new installation. Contacts are not told. The PIN must
  differ from the password, and removing the password removes it too.
- **Erase after wrong passwords.** Optionally, 5, 10 or 20 wrong passwords in a row erase everything
  as the emergency PIN does. The lock screen does not say so, the waits between attempts still apply,
  and the right password starts the count again.
- **Incognito keyboard.** Every text field asks the keyboard not to learn from what is typed, so that
  words do not end up in its dictionary or in its maker's cloud. The common keyboards respect this, and
  Gboard shows its incognito sign; a keyboard may ignore it.
- **Screenshots** are blocked by default, which also hides the app in the list of recent apps.
- **App icon.** The app can appear on the home screen as *Calculator*, *Notes* or *Weather*, with a
  plain icon. Notifications then carry that name and say nothing about messages or names. The real name
  still appears in the phone's list of apps in the system settings, and inside the app, after the lock
  screen, which shows neither name nor logo. Some launchers take a moment to show the change.
- **Disguise screens.** With an app password, a disguised app opens as a working calculator, notes or
  weather app instead of the lock screen. The password, the cover password or the emergency PIN does
  there what it does on the lock screen when typed as a number followed by = in the calculator (holding
  = shows the plain lock screen, for passwords with letters), searched for in the notes, or entered as
  the city in the weather app, after holding the city's name. A wrong code shows nothing, and tries made
  there are neither counted nor slowed down, as most of what is typed is no try at all: the password
  should be long. Notes and the city are kept apart, encrypted under the Keystore key only, and a code
  is never stored as the city. The weather is made up from the city and the date, and marked as
  offline: asking a weather service would tell it where the phone is.
- **Panic button.** A *Quick lock* tile, which the user adds to the quick settings, and panic apps that
  follow PanicKit, such as Ripple, close the app at once without showing it, which locks it if it has a
  password. As chosen, they also disguise it as a calculator, or erase everything as the emergency PIN
  does; the tile asks before erasing. Any app can send a panic request, so only the one panic app that
  the user connected may hide or erase: Android names the sender of a request that expects an answer,
  as PanicKit's do, and connecting is confirmed on screen. Other requests only close and lock.
- **If the app is not opened.** Optionally, after 3, 7, 14 or 30 days without the user opening their
  own profile: a plain reminder a day before, then a message written in advance to chosen contacts, then,
  if chosen, erasing everything, a day after the message so that it can go out, or at once without
  one. An alarm and the phone's start-up wake the app to check, so it also works while the app is not
  running; Android may deliver such alarms an hour or so late. Erasing needs no password; the message
  can only be sent while the user's profile is open, without a password or unlocked.
- **Cover profile.** With an app password, a cover password opens a second, separate profile instead
  of the user's own: its own name, keys, Tor address, contacts and files, in a directory of its own and
  under its own data key. It is set up empty, by typing the cover password on the lock screen. In it,
  the settings about passwords, the emergency PIN, panic, not opening and the cover itself do not
  appear. One process opens one profile, so while the cover is open, the user's own receives nothing.
  Checking the lock takes the same time with or without a cover profile. Opening the cover does not
  count as opening the app. This is not a strong denial: someone who knows the app, or looks at its
  files with the phone's keys, can tell that a second profile exists.

## Contact requests

Whoever has your code can ask to be added, with their name and up to 200 characters. The request is
encrypted to you and proves that the sender holds their keys. It waits under *Contact requests*, where
you can **accept**, **decline** or **block**. The notification says only that there is a request.

- The sender's app learns that the request has arrived at your phone, and nothing else. The answer is
  the same whether it was kept, ignored because of a limit, or blocked. Only accepting shows.
- **Limits** keep floods out: three requests a day from one sender, ten an hour and thirty waiting from all
  together. A block is permanent until you lift it or add the person yourself.
- Requests from anyone with your code can be **switched off**. Then only invitations get through.
- An **invitation** is a contact code with a random token. It is good for one request, within 24 hours,
  and can be revoked. Such a request is marked *Invited* and passes the limits and the switch, but not
  a block. You still have to accept it.

## Verified contacts

A contact is **unverified** until you make sure that the keys belong to the person: compare the 60-digit
safety number, which is the same on both phones, or scan their code from their own phone. The app does
not show the profile picture or pictures of unverified contacts, and downloads none of their files,
unless you ask.

Keys never change for a contact: other keys are always another contact. If you scan a code that does not
match, or add someone else who uses the address of a verified contact, that contact becomes unverified
again and the app shows a warning. A request under the name of one of your contacts is pointed out too.

Contacts from before this feature start as unverified.

A contact's app can also **start over** with the same keys, after it was reinstalled, moved to another
phone or restored from a backup. It then opens a new session while yours still holds the old one, in
which the contact had written before. The chat and the contact's details then show a warning until you
tap *OK*: if the contact did none of these things, someone else may have their keys. Two phones that
start talking at the same moment are not taken for this.

## Chats

**Emoji** can be picked from the button in the message field, or typed with any keyboard. The app draws
them with a font of its own, the same on every phone, so that an older Android shows newer emoji too
and nothing has to be downloaded. Before 0.12, Android's default asked Google Play Services for that
font. Emoji picked lately are kept in memory only.

**Disappearing messages** are set for each chat in its details: off, 5 minutes, 1 hour, 1 day or
1 week. The contact is told and the same time applies on both phones, to new messages only. A message
you send is counted from the moment it is sent, a message you receive from the moment you see it, so
unread messages wait for you. Once their time is up, they are deleted with their files. They are left
out of backups, and their notifications never show names or text. Both sides need 0.12 or later: an
older app refuses the change. Nothing stops anyone from photographing a message first.

**Hidden chats** leave the chat list under a code of at least four characters, chosen in the contact's
details. Their notifications show no names or text, and their unread messages are not counted. To see
them, enter the code under Settings, Lock and privacy, Hidden chats: they stay on show until you tap
*Hide again*, lock the app, or leave it for a minute. Any code is accepted, and with one that hides
nothing the list simply stays as it was, so the app never tells whether a code is right. Several codes
can be used for different chats. The code is stored only as an Argon2id hash, salted with your own
fingerprint. A forgotten code cannot be recovered, but adding the contact's code again shows the chat
in the list again.

**Answering** a message: hold it and choose *Reply*. The answer carries the id of the message it
answers, and both phones show it above the answer. **Deleting**: any message can be deleted on this
phone only; your own can also be deleted for everyone. Then the contact's app is asked, as soon as it
can be reached, to remove its copy and the file, which 0.17 and later do. What they already read, copied
or saved stays with them, and a changed app could ignore the request.

These travel in a few bytes after the text, which earlier versions do not read: they show an answer as a
plain message, and a request to delete looks to them like a confirmation for a file they do not have, so
they ignore it. Kinds of message that a version does not know are accepted and ignored, so that adding
more later never makes an older app refuse messages.

**Personal notes**, from the button at the top of the chats, are a chat with yourself: never sent, stored
encrypted like the messages.

### Voice disguise

All on the phone, nothing in a cloud. Each recording is cut into overlapping frames of 64 ms; in each,
the spectrum is split into its envelope, found from the first terms of the cepstrum, which carries the
vowels and much of what makes a voice someone's own, and the fine structure, which carries the pitch.
A phase vocoder moves the pitch, and the envelope is stretched on its own, so that a voice moved up or
down still sounds like a person. *Woman*, *Man*, *Child* and *Deep* aim at a typical pitch for that kind
of voice from wherever the speaker's own is, by at least 12%, and move the envelope part of the way with
it, as it differs between real speakers. *Robot* keeps only the envelope over a steady buzz, so the
speaker's pitch and its movement are gone. Each message gets a small random change of its own, so that
comparing messages does not reveal the settings.

What it does not do: a changed pitch can partly be undone by someone who knows how, and accent, rhythm,
way of speaking and words stay. It is meant to stop strangers from recognising a voice, not an expert;
the app says so before sending.

## Calls

The phone button at the top of a chat **calls** the contact. It tries the ways that reach them in the
same order as messages, nearby first, and uses the first that connects; the call screen says which.
First a message of a new kind is delivered, sealed by the ratchet like any other, carrying a random
call id. Then, on the same authenticated connection, a frame repeats that id: the phone that is called
rings only for an id it has just received from a contact, within 30 seconds, so a stranger who knows
the address cannot ring. Answering, declining, hanging up and being busy are one-byte frames, and the
sound goes in frames of its own, each with one encoded packet of 20 ms. The connection is encrypted as
for messages; nothing passes through a server.

Sound is recorded at 16 kHz in mono, with Android's echo cancelling, noise reduction and gain control
where the phone has them. It is encoded as Opus at 16 kbit/s, 8 kbit/s if *Smallest* is chosen under
*Data and downloads*; Android 9 and older have no Opus encoder and use AAC-LC at 24 kbit/s. Each phone
decodes what the other sends, whichever it is. The receiving side keeps about 160 ms in hand, more if
packets arrive unevenly, up to 400 ms, and plays silence if they stop coming.

Over Tor, measured between two emulators on home Wi-Fi with packets like those of a call, the time
there and back was 250 to 350 ms in the middle and rarely more than 600 ms, with no packets lost: a
word arrives about a third of a second after it is said. On Wi-Fi nearby it is much less.

The **voice** can be changed during the call with the same presets as voice messages (see *Voice
disguise*), frame by frame as it is spoken, which adds 64 ms. As the speaker's pitch cannot be measured
in advance, the change aims from a typical voice for the first three seconds of speech, then from the
speaker's own. Calls start in the voice last chosen for voice messages.

A call **rings** with the app in the background or the phone locked: a notification with a ringtone,
*Answer* and *Decline*, which never names the caller, and which can show the call screen over the lock
screen while it rings. During the call a foreground service keeps the microphone on with the screen
off; the screen goes dark when the phone is held to the ear. A call that is not answered stops ringing
after 45 seconds. Each call leaves a line in the chat with its length, or that it was missed, declined,
busy or not answered. That line is kept on this phone only, never sent, never counted as unread, and
disappears with the chat's other messages.

While talking, each phone sends a small sign every 4 seconds that it is still there, also when it is
muted. A phone that has heard such signs and then receives nothing at all for 18 seconds ends the call
with *Connection lost* and releases the microphone and the camera, as connections can break without
either side being told, above all over Tor. Versions before 0.20.1 pass over these signs and send none;
a call with one of them ends after two minutes of silence.

Both sides need 0.19 or later. With direct connections the contact sees your IP address, as for
messages.

**Video** can be added to a call between two phones on 0.20 or later. The caller's announcement says
that its app has video (one byte after the call id, which 0.19 ignores), and the phone called answers
with a signal of its own right after it starts ringing; a 0.19 phone gets neither and the call stays a
voice call. The camera is off at the start of every call and only the user turns it on; it stops when
the app leaves the screen, and the other phone then shows the contact's picture again.

Pictures from the camera are turned upright, cut to 3:4 and **covered** before anything else sees them:
the faces Android's detector finds, looked for on the newest picture about as often as the phone
manages, are covered in each frame wherever a face was seen in the last 1.2 seconds, with a wide margin
for movement, so that a face the detector misses for a moment stays covered. Nothing is shown or sent
until the first look is done. The choices are those of videos in the chat (emoji, blurred, black, or
not covered), and *Blur all but the middle* also blurs everything outside the middle of the picture.
The small picture in the corner is what is sent, after covering.

The covered pictures are encoded with the phone's own H.264 encoder (Baseline profile, no B-frames, a
full picture every 3 seconds), 240 by 320 at 12 frames a second, or 144 by 192 at 8 with *Smallest*.
Each encoded picture goes in a frame of its own on the call's connection, after the encoder's setup
before each full picture, so the other phone can start at any of them. The other phone confirms each
picture it receives; the sender lets at most a third of a second more than the shortest round trip be
on its way and skips pictures beyond that, and lowers the bit rate by a quarter whenever round trips
grow by half a second, raising it again after three calm seconds. Pictures start at 160 kbit/s and stay
between 48 and 450 kbit/s; with *Smallest* between 24 and 64. The receiving phone shows each picture as
soon as it is decoded, and asks for a full picture when it has to start again.

## Contacts and notifications

**Your own name** can be changed under Settings, your profile. Contacts get the new one encrypted, as
soon as the two phones can connect. Your keys stay the same. Someone who gave you a name of their own
keeps seeing that.

A contact can be **renamed**; only you see that name. **Removing** one deletes the whole conversation
from your device. They are not told, and their messages are refused. To write again, they need to send a new request.

**Notifications** say only that a message has arrived. Android and other apps may keep what a
notification shows, so names and text appear there only if you switch that on in the settings.

## Running in the background

No server can wake the app, so it has to stay connected. Android and some manufacturers suspend apps to
save battery, and then messages arrive late or not at all. The app explains this once after you create
or import a profile, and later under Settings, *Running in the background*. There you can let Android
exempt it from battery optimisation.

**Samsung phones** need one more step, which only the user can take: in the battery settings, open the
background usage limits and add Onion Messenger to the apps that never sleep.

## Hard conditions

- **Data and downloads**, under Settings: how large pictures, videos and voice are sent (see *Files*),
  and up to which size files are downloaded without asking.
- **Connection check**, under Settings: what usually stops messages, using only what Android and the
  app already know, with nothing sent to check. It shows whether there is a network and whether Android
  found the internet on it, whether Android's data saver blocks the app in the background, battery
  optimisation, whether the clock is set automatically (Tor cannot connect with a clock more than about
  an hour off), each connection's state with advice to try bridges when Tor has been trying for long,
  how many contacts have been out of reach lately, and the data the app has used since the phone
  started.
- **Safety guide**, under Settings: short advice for people at risk, in the app so that it can be read
  without internet, in all eleven languages: what the app protects and what not, checking contacts,
  locking the app, if the phone may be taken, pictures and voice, not being located, censorship, getting
  the app safely, and the phone itself.

## Connections

Each can be switched on and off in the settings. When several reach a contact, the app tries them
in this order:

| Connection | Default | Works | Who learns what |
|------------|---------|-------|-----------------|
| Wi-Fi      | Off | Same local network, even without internet | Others on the network see that you use the app |
| Bluetooth  | Off | Within a few metres, Android 10 or later | People nearby see that someone uses the app |
| Direct IP  | Off | If at least one side is reachable from the internet | The contact and the networks in between see both IP addresses |
| Tor        | On  | Anywhere with internet | Your network sees that you use Tor |
| I2P        | Off | Anywhere with internet | Your network and the I2P routers you connect to see that you use I2P |

**Direct IP** is also off for each contact until you allow it. An IP address is never sent to a
contact you have not allowed, and it is left out of your contact code unless you include it. The
app does not ask any outside server for your address, so behind a router you need to forward the
port shown in the settings and enter your public address there. Many mobile networks allow no
incoming connections at all.

**Tor bridges** help where Tor is blocked: automatic, built-in obfs4 and Snowflake, or your own bridge
lines (obfs4, Snowflake, WebTunnel or meek). With **automatic bridges** the app asks the Tor Project's
Moat service, as Tor Browser does, which bridges work in the user's country. The request is hidden
inside meek, so it looks like a visit to a site on a content delivery network, and TLS runs through
it to bridges.torproject.org, so nothing in between can read or change the answer. The answer is kept
encrypted for three days. If Tor has not connected after two and a half minutes, the app moves on to
the next kind of bridge, and asks Moat again after the last; if Moat cannot be reached, it tries the
built-in Snowflake, obfs4 and meek bridges. With any kind of bridge, the app also fetches a fresh copy
of the public built-in bridges once a week, so they do not depend on app updates alone.

When Tor keeps connecting without success, the chat list says so, explains that Tor may be blocked
and offers automatic bridges with one tap. If no bridge answers, the app keeps waiting; it never falls
back to connecting to Tor directly. Bridges are not available on 32-bit x86 devices.

Once Tor has connected through bridges, the bridge settings and *Share the app* offer to pass them on:
to a contact as a message, to another app, or as a QR code. A received message that consists of bridge
lines gets a *Use these bridges* button, which asks first and then saves them as the user's own bridges;
the field for one's own bridges can also scan such a QR code. Whoever has a bridge can report it to be
blocked, so the app says to give them only to people one trusts.

**I2P** is a second anonymous network, independent of Tor, for when Tor does not work. The complete
router runs inside the app, so nothing else has to be installed. It runs in hidden mode: your IP
address is not published in the network's directory, and the phone carries no traffic for others. On
its first start it downloads a list of routers over HTTPS from I2P's public servers. It needs more
battery than Tor. If the router fails to connect for five minutes, the app starts it afresh.

When your addresses change, contacts are told in an encrypted message.

## Languages

English is the default. German, French, Spanish, Portuguese, Russian, Chinese, Korean, Japanese,
Arabic and Persian are included and can be chosen in the app. The translations have **not been
reviewed by native speakers**. To add a language, add `res/values-xx/strings.xml`, and list its code
in `AppLanguage.SUPPORTED` and `res/xml/locales_config.xml`.

## Code layout

Everything is in `app/src/main/java/com/onionmessenger/app`.

| Package     | Responsibility |
|-------------|----------------|
| `crypto`    | `Identity` (key pairs, fingerprint), `Ratchet` (messages), `SecureChannel` (connection), `PasswordBox` (backup file) |
| `files`     | `FileStore` (encrypted files), `PictureCleaner`, choosing files and showing them to other apps |
| `contacts`  | `Contact`, `Avatar` and the versioned `ContactCode`, `SafetyNumber` |
| `transport` | The `Transport` interface, its Tor, I2P, Wi-Fi, Bluetooth and direct implementations, and bridges |
| `messenger` | `Messenger` (queue, retries, receiving, downloads), the peer protocol, stored conversations and sessions, requests and invitations, `Backup` |
| `settings`  | Connection settings |
| `storage`   | `Vault`, and `KeystoreVault` for encryption at rest |
| `ui`        | Jetpack Compose screens |

The `i2p` module packs the official I2P router into one jar and moves its own copy of some Bouncy
Castle classes to another package, because it clashes with ours. When updating I2P, copy
`installer/resources/certificates/{reseed,ssl}` from the same release to
`app/src/main/assets/i2p/certificates`.

The texts in all languages are kept in `tools/strings.py` and written with
`python3 tools/strings.py .`

The wire formats are documented where they are implemented: `SecureChannel.kt`, `Ratchet.kt`,
`FileStore.kt`, `ContactCode.kt`, `Protocol.kt` and `Beacon.kt`.

### Adding a transport

Implement `Transport` with its own address scheme (such as `tor:`), add it to the list in
`OnionMessengerApp` and give it a switch in the settings. Encryption, contacts and storage do not
change. Contact codes can carry
several addresses, and the messenger tries those it has a running transport for, in order. The
tests already run the messenger over a second, loopback transport.

## Encryption

There are two layers. First, every connection is encrypted as a whole with fresh X25519 and
ML-KEM-768 keys that are thrown away afterwards, so nobody on a Wi-Fi network or along the internet
path can see which identities are talking. Only someone who has the recipient's contact code gets
past the first step, and the caller reveals who they are only after the recipient has proved it
holds its keys.

Nearby devices find each other through a short tag that only people with the contact code can
recognise. To others it is random and changes regularly.

Inside the connection, messages belong to a **session** between the two people, which follows
[Signal's Double Ratchet specification](https://signal.org/docs/specifications/doubleratchet/) with
one change. The code is our own.

- **Every message has its own key**, taken from a chain that only moves forward. Whoever copies the
  state of a session cannot open messages that were read before.
- **Every time the direction of the conversation changes**, both fresh X25519 and fresh ML-KEM-768
  keys are mixed in. Whoever copied the state is locked out again after one exchange. The
  specification uses X25519 alone here; with both, this holds as long as either of them does.

```
root, chain = HKDF-SHA256(X25519(own, peer) | ML-KEM-768 secret, salt = root, info = domain | SHA-256(keys | ciphertext))
message key = HMAC-SHA256(chain, 1), next chain = HMAC-SHA256(chain, 2)
```

The apps are always connected directly when they talk, so a session starts with one-time keys made
on the spot instead of keys left on a server:

```
secret = X25519(sender identity, one-time) | X25519(ephemeral, recipient identity)
         | X25519(ephemeral, one-time) | ML-KEM-768 secret for the recipient identity | channel binding
```

The first part proves who the sender is, and the last ties the session to the connection. Each state
is saved before it is used, so a crash cannot make the app use a key twice. Up to 256 overtaken or
lost messages can still be opened later. If one side loses its session, for example by importing a
profile, the next message starts a new one.

**Files** are cut into blocks of 64 KiB, each sealed with AES-256-GCM under its number and a random
key made for that file. The key travels in a message like any other. The last block is filled up, so
the network sees only roughly how large a file is.

### Known limits

- The ratchet recovers from a copied *session*, not from stolen *long-term keys*: with those, someone
  can start new sessions in your name until you create a new profile. The app warns when a contact
  starts a new session while an old one was in use, but it cannot tell a new installation from a thief.
- Recovery needs an exchange. While only one side writes, no new keys are mixed in.
- Messages and file keys stay on the phone until you delete the file or the contact, so whoever can
  open the app's storage can read them, ratchet or not. An app password helps only while the key is not
  in memory: after *Lock now* or a restart, not while the app runs behind its lock screen.
- The app password and the emergency PIN are checked on the phone. Someone who copies the storage
  together with the Keystore key, which the phone's hardware is meant to prevent, can try passwords
  offline at the speed Argon2id allows. Choose a long one.
- The emergency PIN only works if it is typed into the app. It does not help against a copy taken
  before, against a phone that is switched off, or against someone who uninstalls the app.
- Proving who the sender is relies on X25519 alone, so it is not post-quantum.
- Padding rounds messages up to 256 bytes, 512 bytes and so on. It hides exact lengths, not whether
  a message is long, and not when messages are sent.
- Anyone who knows your onion or I2P address can tell when you are online. Anyone who has your contact code
  can also download your public keys and recognise your device nearby over Wi-Fi or Bluetooth.
- Wi-Fi, Bluetooth and direct IP show others that you use this app. Use only Tor if that is a risk.
- Tor stores the onion service key in app-private storage, not wrapped by the Keystore. Whoever
  copies it can take over your address and stop messages from reaching you, but cannot read them or
  confirm their delivery.
- Uninstalling the app destroys the identity unless you have exported it.
- All conversations are rewritten on each change, which will become slow with long histories.
- Keys cost nothing to make, so someone with your code can use up the limits for requests and keep others
  from asking. Switch open requests off and give out invitations if that happens.
- *Verified* means what you have checked yourself. The app cannot tell whether you really compared.
- A picture from a verified contact is decoded as soon as it has been downloaded and the chat is on screen. A
  flaw in Android's decoder could be used against you that way. Set automatic downloads to *Never* to
  decide for each file.
- Contacts choose their own name and picture and can change them at any time, even to those of another
  contact. The app does not point out the change. The key fingerprint cannot be copied, and a name you
  give a contact yourself stays.
- A verified contact can fill your storage with files below the download limit. Lower it or remove them.
- Both sides need a current version: one from before the Double Ratchet cannot connect to this one.
- Calls over Tor have a delay of about a third of a second each way, more on a slow circuit. Video
  makes the sound's delay a little longer. The sound and the pictures of a call are not padded: someone watching the traffic can tell that a call is going on, and roughly
  when someone speaks.

### What has been tried

Automated tests cover encryption, the protocol, contact codes, bridge parsing and direct connections
on one machine. Chat over Tor, obfs4, I2P, Wi-Fi and Bluetooth has been tried between two Android
emulators, as have profile pictures, notifications, renaming and removing contacts, and moving a profile by
export, reinstallation and import. With the Double Ratchet and files, the trial was repeated over Tor
only: messages both ways, a photo, a document, and a 30 MB file whose download was cut off and went
on by itself. In one of 17 test starts the I2P router got stuck for an unknown
reason, which is why the app restarts it. Snowflake has
been tried up to connecting.

The release build of 0.9.0-beta, shrunk by R8, was tried the same way between two emulators: text, a
document and a picture over Tor, and text over I2P alone and through an obfs4 bridge. So were contact
requests over Tor: accepting, verifying by safety number, blocking, and an invitation while open requests
were off. Limits, replays and forged requests are covered by automated tests only.

For 0.10.0-beta, the Moat client was tried against the real service from a Mac, through the meek client
of Tor Browser, and in the app on an emulator, debug and release builds: automatic bridges fetched an
answer through the content delivery network and Tor connected in 10 to 60 seconds. Tor also connected
through two WebTunnel bridges entered by hand. With an unreachable bridge, the chat list showed that Tor
could not connect after two and a half minutes, and one tap on automatic bridges connected it. Moving on
to the next kind of bridge after a stall is covered by automated tests only, as no real block was
available to try it against.

For 0.11.0-beta, the release build was installed over 0.10.0-beta with a profile on an emulator, and
the existing data was moved under the data key without loss. Setting the password and the emergency
PIN, *Lock now* (the app restarted without Tor or the connection service), a wrong and a right password,
the lock after one minute and at once in the background, the Calculator icon in the app drawer with a
plain notification, and screenshots coming out black were all tried. The emergency PIN was tried in a
debug build: afterwards the welcome screen appeared, and of the app's 17 files, Tor's onion key among
them, only the new empty lock and a file of Android's own were left.

For 0.12.0-beta, the debug build was tried on an emulator with a contact that could not be reached:
emoji from the picker in a message and in the chat list, the 1-day and 5-minute settings with their label
in the chat, a waiting message gone after five minutes, hiding the chat, a wrong code that changed
nothing, the right code bringing it back, and *Hide again*. Agreeing on the time with the contact, the
warning about a new session and the deletion on both sides are covered by automated tests with two
complete messengers; no second phone was used.

For 0.13.0-beta, *Share the app* was tried on an emulator: the file name and the share menu with Quick
Share, the certificate fingerprint and file hash, and the QR code of the download page.

For 0.14.0-beta, a screen recording made on an emulator was given a place, a make, a model and a date
with Apple's tools, then cleaned: none of them was left, the Android version written by the phone was
gone too, the size was unchanged and macOS still decoded and converted the video. On an emulator, the
keyboard received the no-learning flag; Tor connected through the built-in Snowflake bridges, which then
appeared for sharing; the look for new versions reached GitHub over Tor, and a build calling itself
0.12.0-beta found 0.13.0-beta, showed a notification and, being signed with a debug certificate, the
warning about another certificate; and five wrong passwords erased the app. Bridges received in a
message are covered by automated tests only.

For 0.15.0-beta, on two emulators, a picture chosen with the paper clip was covered by hand, blurred and
black, and one was taken with the in-app camera; both arrived, and the gallery stayed empty. Finding
faces was not tried on a real face.

For 0.16.0-beta, on an emulator: the calculator computed 12+30 and opened the chats for the password
typed as a number; the cover password opened a new, empty profile, whose privacy settings showed no
password, PIN, panic or cover sections, and the real password then opened the real profile; the tile
closed the app; a panic request from an app that was not connected, with erasing chosen, only closed it
and erased nothing; the notes and the weather app opened the chats for the password, and the city was
not stored as the password; and with 3 days chosen and erasing on, a debug build told to pretend that
time had passed showed the reminder at two and a half days and erased everything at three.

0.16.0-beta was then used on the Galaxy Z Fold5, where its new features worked.

For 0.17.0-beta, on two emulators, a voice message was recorded, changed to *Robot*
and then *Woman*, listened to and sent; it arrived, was offered for download as the sender was not
verified, and played on the sender's side; an answer showed what it answered on both; a message deleted for everyone
disappeared from the other phone; a personal note was kept; and with a password asked as soon as the
app is closed and the calculator icon, a picture chosen with the paper clip came back to the send dialog
instead of the calculator. The emulator's microphone records silence, so the changed voices were tried
on recordings on a computer, with the same code. The release was then used on both real phones, the
Galaxy A72 and the Galaxy Z Fold5, where its new features worked.

For 0.18.0-beta, on two emulators, the connection check showed the network, the clock, Tor and the
data used, and the safety guide opened. A 4000 × 3000 JPEG of 1.1 MB went as a WebP of 21 kB, and as
1.1 MB with *Send original*; a picture from the app's camera went as 29 kB. A 30-second 720p screen
recording of 26 MB, without sound, went as 5.0 MB with *Normal* and 1.2 MB with *Save data*. The
emulator's Android raised the bit rate of these small videos to a floor of its own, about three bits a
pixel (since Android 13 the platform may do so; phones differ), which the app cannot switch off, so a
minute of video with *Save data* comes to about 2.4 MB there rather than 1.5 MB. A video with more than
two sound channels first made the app close; it is now mixed to one channel, and a video that cannot be
made smaller leads to the question whether to send the original. Voice messages were sent as
`voice.ogg`. The emulator's microphone records silence, so the voice at 8 kbit/s was listened to from
recordings on a computer. The release was then used on both real phones, the Galaxy A72 and the Galaxy Z
Fold5, where its new features worked, and videos and voice messages went quickly over Tor.

For 0.18.1-beta, on two emulators, a 10-second video recorded in the app went as 2.5 MB instead of 3.8 MB;
the recording was deleted after sending and after cancelling, and the gallery stayed empty. A video
covered with emoji, with everything but one area blurred, arrived in the right places and the right way
up. On the Galaxy Z Fold5, *Cover faces* was used on a video recorded in the app with a clearly visible
face: the emoji covered the face and followed it.

For 0.19.0-beta, two emulators called each other over Tor. The call rang about 11 seconds after the
button was pressed, and after answering both sides sent and received about 50 packets a second, with
one or two moments in half a minute where the sound ran out. Hanging up on either side, declining, and
leaving a call unanswered ended it on both, and the lines in the chat said so. With the called app in
the background, the notification rang and *Answer* in it opened the call; leaving the app during the
call kept the microphone service running. *Robot* was chosen during a call without a break. The
emulator's microphone records silence, so the changed voice was checked in tests. The release was then
used on both real phones, the Galaxy A72 and the Galaxy Z Fold5, where voice calls between them worked
well.

For 0.20.0-beta, two emulators called each other over Tor and turned their cameras on in turn. The
pictures arrived sharp and moving on the other side, from the front and the back camera, while the
sound kept about 200 to 340 ms in hand. Turning a camera off, or leaving the app, brought back the
contact's picture on the other side within two seconds, and coming back to the app started the
pictures again; the sound went on throughout. A call between a 0.20 phone and one without video stayed
a voice call, in tests in both directions. The emulators' cameras show no faces: covering faces live
uses the detector that covered a face in a video on the Galaxy Z Fold5 for 0.18.1.
The release was then used on both real phones, the Galaxy A72 and the Galaxy Z Fold5: sound and
pictures were good, and the face stayed covered while its owner moved.

For 0.20.1-beta, the chat and a video call were tried on an emulator with the size of the Fold's outer
screen, 344 dp wide. One phone was cut off the network during a video call over Tor: the other ended
the call within 21 seconds. A voice call with a phone on 0.20.0 went on while the 0.20.1 phone was
muted for two and a half minutes. The release was then used on both real phones.

An earlier debug build was tried on two real phones, a Galaxy A72 (Android 14) and a Galaxy Z Fold5
(Android 17). Connecting and
sending text and photos worked over Tor, I2P and Wi-Fi. Bluetooth and files of more than 10 MB worked
too. Messages still arrived after an hour with the screen off, but only once the app was set to never
sleep in Samsung's settings. Both phones then moved to the release build of 0.9.0-beta by export and
import, and messages over Tor worked. Not tried on real phones yet: bridges. Direct connections over the
internet have not been made to work between real phones: with only those switched on, the two phones did
not reach each other.

## Building

You need Android Studio with Android SDK Platform 37.0. If `JAVA_HOME` is not set, use the JDK that
comes with Android Studio:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

```bash
./gradlew test
```

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It runs on Android 8.0 (API 26)
and later.

### Release builds

A release has to be signed with your own key. Whoever loses that key can no longer update the app for
those who installed it, so keep copies of it in safe places, and never put it in git. Describe it in
`keystore.properties`, which git ignores:

```properties
storeFile=/path/to/release.jks
storePassword=...
keyAlias=onionmessenger
```

```bash
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. It is unsigned, and cannot be installed, if
`keystore.properties` is missing. R8 removes unused code from release builds but keeps the names.
Tor, I2P and the bridges are left whole (`app/proguard-rules.pro`), because they load classes by name.

Raise `versionCode` in `app/build.gradle.kts` and describe the changes in [CHANGELOG.md](CHANGELOG.md)
for every release. A release does not install over a debug build, because their keys differ: export the
profile, uninstall the debug build, then import the profile.

One test exchanges data between two onion services through the real Tor network. It takes a few
minutes and only runs on request:

```bash
./gradlew test -PliveTor=true
```

Another joins the real I2P network and calls its own address through it:

```bash
./gradlew test -PliveI2p=true
```

## Website

`website/` is plain HTML and CSS with no scripts and no external resources. The pages are written by
`python3 tools/site.py website`. The words are in `tools/site-text`, one folder per language with
English in `en`; `tools/site.py` holds the facts such as the version and the hashes. English pages are at
the top of the site and every other language in a folder of its own, such as `fr/`. A language is left
out if `python3 tools/sitecheck.py` finds that its tags, placeholders or sections differ from English,
so run it after changing a text and change the same place in every language. It needs `cwebp` (`brew install webp`) to
make the small versions of the pictures. All links are relative, so the same files work on a domain
and on an onion service.

Before publishing, add the address of the site:
`python3 tools/site.py website https://onionmessenger.org`. This adds
the canonical links, the sitemap, the rules for crawlers and the preview picture (`social.png`) that
search engines and other apps need.

The screenshots are taken from the running app. After changing the interface, start two emulators on
ports 5580 and 5582 and run this. It **erases the app's data** on them:

```bash
python3 tools/screenshots.py
```

## Logo

`branding/logo-original.png` is the source. On a Mac, this recreates every icon from it:

```bash
swift branding/make-icons.swift . /tmp/icons-preview.png
```

## Licence

[GPL-3.0](LICENSE). The bundled I2P router is mostly in the public domain, with parts under BSD, MIT,
LGPL and similar licences, listed in
[its licence file](https://github.com/i2p/i2p.i2p/blob/master/LICENSE.txt). All software in the app and its
licences are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Update that file with the libraries.

## Contact

Onion Search Engine LLC, 244 Madison Avenue #1031, New York, NY 10016, United States.
General inquiries: info@onionsearchengine.com

To report a vulnerability see [SECURITY.md](SECURITY.md). What happens to personal data is described in
[PRIVACY.md](PRIVACY.md).
