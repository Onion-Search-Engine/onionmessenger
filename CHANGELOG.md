# Changelog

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
