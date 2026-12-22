# Privacy policy

For the Onion Messenger app for Android and its website, onionmessenger.org. Last changed on
18 December 2026, for version 0.20.0.

**In short: the app has no server of ours and no account, and it sends us nothing.** There are no
statistics, advertisements, trackers or automatic crash reports.

## What stays on your phone

Your name, picture, keys, contacts, messages, personal notes, files and settings are stored on your phone only. The
app encrypts them, apart from the key of your Tor address, the caches of Tor and I2P and the chosen
language, which other apps cannot read. If you set an app password, the encryption also depends on
it. Android's own backup is switched off for this app. The emergency PIN, if you set one, erases all
of it, as do too many wrong passwords in a row, the panic button or a connected panic app, or not
opening the app for the days you chose, if you choose so. A cover profile, if you set one up, is stored
the same way, separately from your own. Notes typed into the disguised notes app and the city of the
disguised weather app are encrypted with the phone's Keystore only, so that they can be shown before
the password is entered. The weather app asks no one: its values are made up. Messages set to disappear are deleted from your phone when their time is up, and from your
contact's phone by their app.

When you delete one of your messages for everyone, your contact's app is asked to delete its copy too;
a changed app could ignore that, and what they already read, copied or saved stays with them. Removing a contact deletes the conversation from your phone. Uninstalling the app deletes everything.
Profiles you exported and files you saved elsewhere stay where you put them.

Pictures, videos and voice messages are made smaller on your phone before they are sent, unless you
choose to send the original. A video being made smaller is kept unencrypted, readable by the app only,
for as long as that takes, and deleted right after, or at the next start if the app was stopped
meanwhile. The same goes for a video recorded with the app's camera: it is never saved to the gallery,
and it is deleted once sent or dropped. Faces in videos are looked for and covered on your phone only. The connection check and the safety guide use only what is on your phone: the check reads
what Android already knows about the network, the battery settings and the clock, and sends nothing.

## What others receive

- **Your contacts** receive your name, your picture if you chose one, your addresses, your public keys
  and what you send them. They keep their copy. Neither you nor we can delete it.
- **Someone whose code you add** receives a request with your name, addresses, public keys and the message
  you write with it, even if they do not accept. You only learn if they accept.
- **The networks you use** carry encrypted data. Over Tor or I2P, your internet provider can see that
  you use that network, but not who you talk to. The volunteers who run these networks and the bridges
  are independent of us. On its first start, I2P downloads a list of routers from its public servers.
- **With automatic bridges**, the app asks the Tor Project's bridge service which bridges work in your
  country, every few days or when none connects, and with any bridge it fetches a fresh copy of the
  public bridges once a week. The request goes through a content delivery network, which sees your IP
  address but not the content. The Tor Project sees your IP address and the kinds of bridge the app can
  use, and nothing about you or your contacts.
- **If you switch on the look for new versions**, which is off at first, the app asks GitHub once a day
  through Tor which versions have been published. GitHub sees a request from the Tor network, not your
  IP address. Nothing is downloaded.
- **If you pass on your bridges**, the person or app you give them to receives the bridge lines.
- **On Wi-Fi and Bluetooth**, people nearby can see that someone uses the app.
- **With direct connections**, which are off until you allow them for a contact, that contact and the
  networks in between see your IP address, for calls too.
- **Apps you open a file with** receive that file.

## Permissions

- **Microphone:** only while you record a voice message or are in a call. The recording is kept in
  memory, changed if you chose another voice, and only what you send is stored, encrypted like any file
  you send. The sound of a call is sent as it is spoken, encrypted, and never stored; the chat keeps only
  when the call was and how long it lasted. During a call Android shows that the microphone is in use,
  so that it keeps working with the screen off.
- **Camera:** to scan contact codes, and to take pictures in a chat when you ask. Those are kept in memory
  until you send them, then stored encrypted like any file you send; they never go to the gallery. In a
  call, only after you turn the camera on, and only while the app is on the screen: the pictures are
  covered as you chose, sent as they are filmed, encrypted, and never stored.
- **Bluetooth**, and on Android 11 and older **location**, which those versions require for
  finding Bluetooth devices: only if you switch Bluetooth on. The app does not determine your location.
- **Notifications:** to tell you about new messages and calls. A ringing call may be shown over the lock
  screen, without the caller's name, until it is answered or ends.
- **Starting with the phone:** only to keep checking whether the app has gone unopened for the days
  you chose. Without that choice it does nothing.
- **Network and background use:** to send and receive messages. The app asks before it is exempted from
  battery optimisation, and works without that, though messages may then arrive late.

## The website

The website runs no scripts of its own, sets no cookies and loads nothing from other sites. It is
delivered by Cloudflare, which receives the IP address of visitors and the pages they ask for, and
passes them on to our server. If Cloudflare suspects an attack, it may show a check of its own, with a
script and a cookie.

Downloads and the source code are on GitHub, which receives the same kind of data when you open its
pages. So does Google if you follow the link to Google Play, and if you install the app from there it
knows that you did.

## If you write to us

We receive your email address and what you write, and use them to answer you.

## Contact

Onion Search Engine LLC, 244 Madison Avenue #1031, New York, NY 10016, United States. The email address
is in the [README](README.md#contact).
