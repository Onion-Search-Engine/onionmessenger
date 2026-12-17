# Changelog

## 0.16.0-beta

Emergencies. Still an **experimental beta that nobody has independently audited**.

- A *Quick lock* tile for the quick settings, and support for panic apps that follow PanicKit, such as
  Ripple. Either closes and locks the app at once, or, as chosen, also disguises it or erases everything.
  The tile asks before erasing. Only the panic app the user connected may hide or erase; any other app
  can only make it close and lock.
- If the app is not opened for 3, 7, 14 or 30 days, as chosen: a reminder a day before, then a message
  written in advance to chosen contacts, and erasing everything if chosen, a day after the message.
- A cover profile: a second, separate profile with its own name, address and contacts, opened by a cover
  password typed instead of the real one. In it, the settings about passwords and erasing do not appear.
- A disguised app with a password now opens as a working calculator, notes or weather app. The
  password, the cover password or the emergency PIN typed there (as a number and = in the calculator,
  as a search in the notes, as the city in the weather) does what it does on the lock screen; a wrong
  code shows nothing. The weather is made up and marked as offline: asking a weather service would tell
  it where the phone is.

## 0.15.0-beta

Pictures. Still an **experimental beta that nobody has independently audited**.

- A camera in the chat: pictures are taken inside the app and kept in memory only, never in the
  gallery or anywhere else on the phone unencrypted.
- Before a picture is sent, from the camera or chosen with the paper clip (*Cover faces*), faces are
  looked for on the phone itself, with Android's own detector and no Google services, and covered.
  Anything else can be covered by dragging over it, and a cover removed by tapping it. Covers are
  blurred or black; the blur keeps only a few blocks of average colour, so the face cannot be recovered.
- The picture is sent exactly as shown, as a new JPEG with no hidden details and a neutral name.
  Faces in profile, small or far away may be missed: the screen says so.

## 0.14.0-beta

Quick protection. Still an **experimental beta that nobody has independently audited**.

- Videos in the MP4 family (MP4, MOV, 3GP) lose the place, the device, the dates and other details
  before they are sent, and tracks other than picture and sound, such as a GPS track, are removed.
  Picture and sound are not touched. If a video cannot be understood, the app says so and asks before
  sending it as it is.
- The keyboard is asked not to learn from anything typed in the app; Gboard, for one, then works in its
  incognito mode.
- An option to erase everything after 5, 10 or 20 wrong passwords in a row, as the emergency PIN does.
- Bridges that work can be passed on: to a contact, as a QR code, or to another app, from the bridge
  settings and from *Share the app*. A message with bridges gets a button to use them, and bridges can be
  scanned from a QR code.
- An option to look for new versions once a day, over Tor, with a notification. Nothing is downloaded;
  the screen shows the SHA-256 to compare and warns if the notes name another certificate.

## 0.13.0-beta

Passing the app on. Still an **experimental beta that nobody has independently audited**.

- *Share the app* in Settings: sends the app's own installation file through Android's share menu, so it
  can be passed on without internet or where the website is blocked. The screen shows the signing
  certificate's fingerprint and the file's SHA-256 to compare, and what the receiver has to do.
- The same screen has a QR code and a link to the website's download page.
- The website shows the screens of 0.11 to 0.13.

## 0.12.0-beta

Conversations. Still an **experimental beta that nobody has independently audited**.

- Emoji: a picker in the message field, and a font inside the app, so that they look the same on every
  phone and nothing is fetched from Google Play Services any more.
- Disappearing messages for each chat, after 5 minutes, 1 hour, 1 day or 1 week, agreed with the
  contact. Received messages count from when they are seen. They are left out of backups.
- Hidden chats: out of the list under a code, shown again by entering it in Lock and privacy. The app
  never tells whether a code is right.
- A warning when a contact starts a new session while the old one was still in use, as after a
  reinstall, or if someone else has their keys.
- Notifications for hidden chats and disappearing messages never show names or text.

## 0.11.0-beta

For a phone that someone else may take. Still an **experimental beta that nobody has independently
audited**.

- An optional app password, asked at start and after a chosen time in the background. It protects a
  new data key under which everything stored is encrypted a second time. Existing data is moved over on
  the first start.
- *Lock now*, which closes the app and forgets the key until the password is entered again.
- An emergency PIN that, typed instead of the password, erases all data of the app at once and leaves
  it looking newly installed.
- Screenshots and the preview in recent apps are blocked by default.
- The app can appear on the home screen as Calculator, Notes or Weather, with plain notifications.

## 0.10.0-beta

Getting through where Tor is blocked. Still an **experimental beta that nobody has independently
audited**.

- Automatic bridges, now recommended: the app asks the Tor Project's Moat service, hidden inside meek,
  which bridges work in your country, including WebTunnel, and moves on to another kind if one does not
  connect.
- WebTunnel and meek bridges can also be entered by hand.
- The public built-in bridges are refreshed once a week while bridges are in use, besides with each
  update.
- When Tor keeps connecting without success, the chat list says that it may be blocked and offers
  automatic bridges with one tap.
- The privacy policy explains what the Tor Project and the content delivery network see when bridges
  are fetched.

## 0.9.0-beta

The first public version. It is an **experimental beta that nobody has independently audited**: do not
use it where your safety depends on secrecy. The known limits are listed in the [README](README.md).

- One-to-one text messages between two phones, without a server or an account. Messages to someone who
  is offline wait on the sender's phone.
- Connections over Tor, with obfs4 and Snowflake bridges, I2P, local Wi-Fi, Bluetooth and, if allowed
  for a contact, direct IP. Only Tor is on at first.
- A Double Ratchet that mixes X25519 and ML-KEM-768, inside connections that are encrypted as a whole.
- Files of up to 100 MB, which go on where they stopped if the connection drops. Place, time and other
  hidden details are removed from pictures before sending.
- Small previews of received pictures in the chat.
- Contact codes as QR codes or text, with a fingerprint of the keys.
- Contact requests that you accept, decline or block, with limits against floods, and invitations that
  work once.
- Verified contacts, by safety number or by scanning. Nothing from anyone else is downloaded or shown
  unasked.
- A name and a picture that you can change at any time, and renaming and removing contacts.
- Encrypted export and import of a profile.
- Notifications that show names and text only if you choose so.
- An explanation of how to keep Android, and Samsung in particular, from putting the app to sleep.
- Eleven languages. The translations have not been reviewed by native speakers.

Later versions may change the protocol in a way that requires both sides to update.
