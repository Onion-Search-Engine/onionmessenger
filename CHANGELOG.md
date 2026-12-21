# Changelog

## 0.20.3-beta

The same app as 0.20.2, built again from the commit of its tag, so that anyone can build the same APK
from the source and compare it, as F-Droid does. Still an **experimental beta that nobody has
independently audited**.

- The APK of 0.20.2 named the commit before the last change to the changelog, so it could not be
  matched with the tag. Nothing in the app was different.

## 0.20.2-beta

Ready for F-Droid and IzzyOnDroid. The app works as in 0.20.1. Still an **experimental beta that nobody
has independently audited**.

- The APK and the bundle no longer contain the list of libraries that Android Studio adds, encrypted for
  Google alone.
- Each release also has an APK for arm64 phones alone, about half the size: same version, same
  signature, from the same build. Phones with other processors keep using the APK for every phone.
- The store texts and pictures, in 11 languages, are in `fastlane/metadata/android`, where F-Droid and
  IzzyOnDroid read them.

## 0.20.1-beta

Clearer buttons on narrow screens, and calls that end when the connection does. Still an
**experimental beta that nobody has independently audited**.

- When the connection of a call breaks without either phone being told, the call now ends after about
  18 seconds with *Connection lost*, and the microphone and the camera are released. Before, one of
  the two phones could stay in the call for two minutes. This works between two phones on 0.20.1 or
  later; with an older one the limit stays two minutes.
- Muting the microphone for more than two minutes no longer ends a voice call.
- *Hang up* works at once even if the connection is stuck.
- Video calls: *Mute*, *Speaker*, *Camera* and *Switch* are round buttons side by side, and how faces are
  covered has a line of its own. On narrow screens, such as the outer one of a folding phone, the words
  were unreadable and left little room for the picture.
- Chats: files and the camera are behind one *+* button, and the microphone takes the place of *Send*
  until there is something to send, which leaves more room for the message.

## 0.20.0-beta

Video calls. Still an **experimental beta that nobody has independently audited**.

- During a call, *Turn camera on* sends a small picture, 240 by 320 pixels at 12 frames a second, made
  with the phone's own H.264 encoder. With *Smallest* it is 144 by 192 at 8 frames a second. The camera
  is off at the start of every call, and turns off by itself when the app leaves the screen: it is
  never used in the background. The sound goes on without it.
- Faces are covered as they are filmed, with the same detector and the same choices as videos sent in
  the chat: an emoji, blurred, or black, or not covered. A face the detector loses for a moment stays
  covered for a little more than a second, and nothing is sent until the first look for faces is done.
  *Blur all but the middle* blurs everything outside the middle of the picture as well. The small
  picture in the corner is exactly what the other person sees.
- The quality follows the connection: the other phone confirms each picture as it arrives, and while
  too many are still on their way pictures are skipped and the bit rate lowered, from 160 kbit/s down
  to 48 kbit/s over a slow Tor circuit, and up to 450 kbit/s where the connection allows. The sound
  keeps its place.
- The front and back cameras can be switched during the call.
- Video needs 0.20 or later on both phones. A call with a phone on 0.19 stays a voice call, as before.

## 0.19.0-beta

Voice calls. Still an **experimental beta that nobody has independently audited**.

- The phone button at the top of a chat calls the contact, over the quickest way that reaches them:
  Wi-Fi nearby, Bluetooth, a direct connection if allowed, then Tor or I2P. The call is announced in a
  message sealed like any other, so only a contact can ring, and the sound then goes both ways on that
  same encrypted connection. No server is involved.
- Sound is recorded at 16 kHz with the phone's echo cancelling and noise reduction, and sent as Opus at
  16 kbit/s, 8 kbit/s with *Smallest*; Android 9 and older use AAC at 24 kbit/s. Over Tor a word takes
  about a third of a second to arrive, so the two sides should leave a short pause before answering.
- The voice can be changed during the call, as for voice messages: *Woman*, *Man*, *Child*, *Deep* or
  *Robot*, from the button on the call screen. Calls start with the voice last chosen for voice
  messages. The change adds about 70 ms.
- A call rings with the app in the background or the phone locked, with *Answer* and *Decline* in the
  notification, which never names the caller. During a call the microphone stays on with the screen
  off; the screen goes dark when the phone is held to the ear.
- Each call leaves a line in the chat: its length, or that it was missed, declined, busy or not
  answered. The line stays on this phone and disappears with the chat's other messages.
- Both sides need 0.19 or later.

## 0.18.2-beta

Smaller files. Still an **experimental beta that nobody has independently audited**.

- A new level under Settings, *Data and downloads*: *Smallest*, for slow, blocked or costly
  connections. Pictures up to 800 pixels, videos at 240p and 12 frames a second (about 1 MB a minute),
  voice in Opus at 6 kbit/s. On a metered network nothing is downloaded without asking.
- Videos are now encoded at a constant bit rate, which phones keep to. With a variable one, Android 13
  and later kept a minimum quality of their own and could send twice the bytes asked for. *Save data*
  now asks for about 2 MB a minute, which it actually gets.
- Long pauses in voice messages are shortened, except with *Original*.
- The send dialog offers every level for the single picture or video, starting from the setting, and
  shows roughly how large a video will become. A video larger than 100 MB can now be chosen and made
  smaller.

## 0.18.1-beta

Videos. Still an **experimental beta that nobody has independently audited**.

- The camera button can now record a video, with *Photo* and *Video* at the top of the camera and
  sound that can be switched off. A video is recorded into a file only the app can read, never into the
  gallery, for at most five minutes. It is made smaller as chosen under *Data and downloads*, its
  hidden details are removed, and the file is deleted once it is sent or dropped, or at the next start.
- *Cover faces* now works for videos too, recorded in the app or chosen with the paper clip. The video
  is looked through on the phone, a frame every quarter of a second, with Android's own face detector;
  between two looks a face is followed from one place to the next, and a face seen in only one of them
  is still covered. Covered areas are made about 30% larger than the face, as people move. Before
  sending, any moment can be checked with a slider exactly as it will look. Areas can be covered by hand
  for the whole video, or everything but one area blurred. A cover is a blur into a few blocks of
  average colour, from which the face cannot be recovered, black, or an emoji over such a blur. The
  covering is drawn on the phone's graphics chip as the video is encoded anew, so the original pixels of
  a covered face are not in the file that is sent. Faces in profile, turned away or far off may be
  missed, and the screen says so. If covering fails, the video is not sent.

## 0.18.0-beta

Hard conditions. Still an **experimental beta that nobody has independently audited**.

- Pictures, videos and voice messages are made smaller before sending, on the phone, as chosen under
  Settings, *Data and downloads*:
  - *Normal*, the default: pictures at up to 1600 pixels as WebP, videos at 480p (H.264, about
    600 kbit/s, mono sound), voice in Opus at 16 kbit/s.
  - *Save data*: pictures at up to 1024 pixels, videos at 360p and 15 frames a second, asking for about
    1.5 MB a minute (Android 13 and later may raise that to about 2.5 MB, which the app cannot prevent),
    voice in Opus at 8 kbit/s. On a metered network nothing is downloaded without asking.
  - *Original*: pictures and videos as they are, only without hidden details.
  The send dialog also offers *Send original* for a single picture or video. Videos are encoded by the
  phone's own encoders through AndroidX Media3 Transformer, so the app ships no codec; if the phone
  cannot do it, the app asks before sending the original. Hidden details are removed at every size, and
  a picture drawn anew carries nothing but the image.
- Voice messages are now Opus in an Ogg stream, put together in memory. Android 8 and 9 have no Opus
  encoder and keep AAC. Earlier versions show an Opus voice message as a file that can be downloaded
  and opened.
- *Save a copy* turns a WebP picture into JPEG, which more apps open. Every version of the app shows
  WebP pictures in the chat.
- A *Connection check* under Settings: what usually stops messages, from what Android and the app
  already know, with nothing sent to check. Network and internet, Android's data saver, battery
  optimisation, an automatic clock, the state of each connection with advice on bridges, contacts out
  of reach, and the data used.
- A *Safety guide* under Settings, readable without internet, in all eleven languages: what the app
  protects and what not, checking contacts, locking the app, if the phone may be taken, pictures and
  voice, not being located, censorship, getting the app safely, and the phone itself.

## 0.17.0-beta

Chats. Still an **experimental beta that nobody has independently audited**.

- Voice messages, up to five minutes, recorded with the microphone button. Before sending, the voice can
  be changed on the phone: own voice, woman, man, child, deep or robot, with a preview to listen to first.
  Only the changed voice is encoded and sent, as AAC at 24 kbit/s; the recording stays in memory and is
  dropped. Each message is changed a little differently. The screen says honestly what this is for:
  strangers will find it hard to recognise the voice, an expert may partly undo a changed pitch, and
  accent, way of speaking and words stay. *Robot* changes the most. The microphone permission is asked
  for only on the first tap.
- Answering a message: hold it and choose *Reply*. The answer shows the message it answers, on both
  phones.
- Taking back a message: hold one of your own and choose *Delete for everyone*. It is removed here and,
  as soon as the contact can be reached, from their phone too, with its file. What they have already read,
  copied or saved stays with them, and a changed app could ignore the request: the app says so. Any
  message can also be deleted on this phone only.
- Personal notes, from the button at the top of the chats: a chat with yourself that never sends
  anything, kept encrypted like the messages, and in a backup only if it includes the messages.
- Pictures: faces can now also be covered by an emoji, drawn larger than the face over a blurred area,
  so nothing shows past its edges.
- Fixed: with a password set to be asked as soon as the app is closed, choosing a file with the paper
  clip locked the app, and the file was lost. Coming back from the app's own file picker, or from saving a
  copy, now does not lock, if within five minutes. Leaving the app in any other way still locks it, and
  *Lock now*, the panic tile and panic apps are unchanged.
- Earlier versions show answers as plain messages and ignore requests to delete; nothing they receive
  from this version is refused.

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
