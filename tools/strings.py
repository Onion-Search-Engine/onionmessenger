# Writes the texts of the app in all languages: python3 tools/strings.py .
import os,sys
keys='''back storage_error_title storage_error_body welcome_title welcome_body welcome_warning name_label create_profile
transport_lan transport_bt transport_ip status_off status_connecting status_no_network status_ready status_blocked status_unsupported status_failed
offline connect disconnect all_off settings contacts_empty_title contacts_empty_body my_code add_contact no_messages message_from_me
my_code_body my_code_waiting my_code_qr my_address key_fingerprint copy share clipboard_label include_ip include_ip_body
scan scan_prompt code_label code_invalid code_own code_unreachable verify_fingerprint
message_label send status_queued status_delivered chat_empty issue_unreachable issue_rejected issue_key_mismatch message_too_long
contact_details addresses no_addresses allow_direct allow_direct_body connections tor_body lan_body bt_body ip_body ip_port ip_host ip_host_help save
bridges bridges_body bridge_none bridge_obfs4 bridge_snowflake bridge_custom bridge_lines bridge_lines_help bridge_invalid
language language_system notification_title notification_text channel_name channel_description chats profile profile_body choose_picture remove_picture picture_body name_body background background_body background_allowed background_restricted background_allow background_samsung background_samsung_body background_open background_continue backup backup_body export_title export_body import_title import_body choose_backup password password_help password_repeat password_mismatch include_messages include_messages_body export_done import_wrong import_invalid file_error one_device replace_title replace_body replace cancel i2p_body preview preview_body new_message messages rename rename_body contact_name original_name remove_contact remove_title remove_body issue_no_space attach send_file_title send_file_picture send_file_other file_preparing file_too_large file_waiting file_progress file_gone download open save_copy save_copy_note delete_file file_received_body no_app auto_download auto_download_body never up_to requests requests_body requests_empty requests_open requests_open_body request_new request_accept request_decline request_decline_all request_block request_same_name request_waiting request_note invited unverified verified unverified_body key_alert invites invites_body invite_create invite_until invite_revoke invite_over blocked unblock verify_title verify_body safety_number verify_scan mark_verified mark_unverified in_person in_person_body
bridge_auto bridge_auto_body bridge_use_auto tor_stalled tor_stalled_none tor_stalled_auto tor_stalled_other
lock_title lock_unlock lock_wrong lock_wait privacy privacy_on privacy_off app_password app_password_body password_set password_change password_remove password_current password_new password_same_as_pin auto_lock auto_lock_now auto_lock_after lock_now lock_now_body emergency_pin emergency_pin_body pin_set pin_change pin_remove pin_label pin_repeat pin_same_as_password screenshots screenshots_body disguise disguise_body disguise_calculator disguise_notes disguise_weather disguise_notification disguise_running
session_renewed understood expiry expiry_body expiry_off expiry_minutes expiry_hour expiry_day expiry_week expiry_label hide_chat hide_chat_body hide_code hide_repeat hide_confirm unhide_chat hidden_chats hidden_chats_body hidden_show hidden_shown hidden_hide_again emoji keyboard
share_app share_app_body share_offline share_offline_body share_send share_receiver share_receiver_body share_certificate share_file_hash share_hashing share_online share_online_body share_link
send_file_video video_not_cleaned video_not_cleaned_body video_send_anyway
wipe_after wipe_after_body wipe_after_attempts wipe_after_never bridges_share bridges_share_body bridges_share_none bridges_share_qr bridges_share_lines bridges_send_contact bridges_sent bridges_use bridges_use_body bridges_use_confirm bridges_scan updates updates_on update_available updates_body updates_check updates_check_body updates_not_yet updates_checked update_install_body update_other_certificate update_download_page update_notes
camera camera_take camera_switch picture_edit picture_cover picture_finding_faces picture_no_faces picture_faces picture_edit_help picture_blur picture_black
panic_tile panic_erase_confirm panic_erase panic_connect_title panic_connect_body panic_connect panic panic_body panic_lock panic_hide panic_erase_all panic_no_password panic_no_app panic_app panic_disconnect idle idle_body idle_never idle_days idle_erase idle_erase_body farewell farewell_body farewell_text farewell_no_contacts farewell_remove idle_reminders idle_reminder cover cover_body cover_set cover_change cover_remove cover_password cover_taken disguise_screens calculator_error notes_done notes_delete notes_title notes_text notes_search notes_none notes_not_found notes_new weather_sunny weather_partly_cloudy weather_cloudy weather_rain weather_showers weather_choose_city weather_offline weather_city weather_set
disguise_needs_password
voice_title voice_choose voice_own voice_woman voice_man voice_child voice_deep voice_robot voice_warning voice_own_warning voice_record voice_stop voice_recording voice_working voice_listen voice_again voice_failed voice_play voice_cannot_play
reply reply_you reply_cancel delete_here delete_everyone delete_everyone_title delete_everyone_body message_actions
notes_self notes_self_body notes_self_write notes_self_add picture_emoji
data_saver data_saver_body check check_menu check_body check_phone check_no_network check_no_network_body check_not_validated check_not_validated_body check_network check_restricted check_restricted_body check_battery check_battery_body check_clock check_clock_manual check_clock_body check_tor_blocked check_tor_blocked_bridges check_none_on check_contacts check_contacts_fine check_contacts_unreachable check_contacts_unreachable_body check_data check_data_used check_data_saver_on check_data_saver_off check_kind_vpn check_kind_wifi check_kind_mobile guide guide_menu guide_body guide_limits_title guide_limits guide_verify_title guide_verify guide_lock_title guide_lock guide_taken_title guide_taken guide_media_title guide_media guide_located_title guide_located guide_censored_title guide_censored guide_install_title guide_install guide_phone_title guide_phone
data_downloads send_size send_normal send_normal_body send_original_level send_original_body send_smaller_picture send_smaller_video send_original video_not_shrunk video_not_shrunk_body
camera_photo camera_video camera_sound_on camera_sound_off camera_record camera_stop_recording video_send_title video_recorded_body
video_cover video_finding_faces video_faces video_no_faces video_cover_help video_keep video_keep_help
send_minimum send_minimum_body send_about
call call_microphone call_calling call_ringing call_incoming call_answer call_decline call_hang_up call_mute call_speaker call_over call_route_wifi call_route_internet call_ended call_declined call_busy call_no_answer call_unreachable call_lost call_missed
calls call_ongoing_channel call_ongoing call_incoming_body
call_voice
call_outgoing call_cancelled
call_your_picture call_camera_starting call_camera_denied call_camera_on call_camera_off call_switch_camera call_faces call_blur_rest call_faces_note call_faces_shown
attach_menu call_camera call_switch'''.split()
T={}
T['en']='''Back
Your data cannot be opened
The encrypted storage on this device could not be read. Nothing has been deleted or overwritten.
Welcome to Onion Messenger
Messages travel directly between devices. There is no account and no server. Choose the name your contacts will see.
This is an experimental beta that has not been independently audited. Do not rely on it where your safety depends on secrecy.
Your name
Create profile
Wi-Fi
Bluetooth
Direct IP
Off
Connecting: %1$d%%
No network
On
Turn Bluetooth on and allow access
Not supported on this device
Error: %1$s
You are offline
Connect
Disconnect
All connections are switched off in the settings
Settings
No contacts yet
Share your code, or add the code of someone else. You can write to each other once the request has been accepted.
My code
Add contact
No messages yet
You: %1$s
Let your contact scan this, or send it to them through a channel you both trust.
You have no address yet. Until Tor or I2P has connected for the first time, this code only works nearby, over Wi-Fi or Bluetooth.
QR code with your contact code
Your address
Key fingerprint
Copy
Share
Onion Messenger contact code
Include my IP address
Anyone who sees this code will learn your IP address.
Scan QR code
Point the camera at your contact's code
Contact code
This is not a valid contact code
This is your own code
This contact uses only connections this version does not support
If this code did not come straight from your contact's screen, compare the fingerprint with them.
Message
Send
Waiting
Delivered
Say hello to %1$s
%1$s cannot be reached right now. Waiting messages are sent automatically.
%1$s has not accepted your messages. Have they added your code?
The keys found at this address do not belong to %1$s. Nothing was sent. Ask them for a new code.
This message is too long
Contact details
Addresses
None known
Allow direct connection
Faster than Tor, but you and %1$s will see each other's IP address. Both of you must allow it.
Connections
Hides where you are and who you talk to. Recommended.
Finds contacts on the same network, even without internet. Others on the network can see that you use this app.
Finds contacts a few metres away, even without internet. People nearby can see that someone is using this app.
Connects over the internet without Tor, only with contacts you allow. They and the network operators can see your IP address.
Port
Public address (optional)
Fill this in if your router forwards port %1$s to this device.
Save
Tor bridge
Use a bridge if Tor is blocked where you are.
No bridge
Built-in obfs4
Built-in Snowflake
My own bridges
Bridges, one per line
Get them from bridges.torproject.org or from @GetBridgesBot on Telegram.
This is not a valid bridge
Language
System default
Onion Messenger is running
Your contacts can reach you
Connection
Shown while your contacts can reach you
Chats
Profile
Picture, keys and backup
Choose picture
Remove
Your contacts see this picture. It is sent to them encrypted.
Your contacts see this name. It is sent to them encrypted.
Running in the background
Messages come straight from the other phone, so this app has to stay reachable. Android may put it to sleep to save battery, and then messages arrive late or not at all. Staying awake uses a little more battery.
The app may stay awake
Android may put the app to sleep
Allow it to stay awake
On Samsung phones
Samsung also puts apps to sleep by its own rules. In the battery settings, open the background usage limits and add Onion Messenger to the apps that never sleep.
Open battery settings
Continue
Backup
Export or import your profile
Export profile
Saves your keys, name, picture, contacts, settings and Tor and I2P addresses in one encrypted file. Anyone who has the file and the password can read it and act as you.
Import profile
Opens a file made with “Export profile”. It replaces the profile on this device.
Choose file
Password
At least %1$s characters. It cannot be recovered if you forget it.
Repeat password
The passwords do not match
Include messages
Turn this off to save only your profile and contacts. Files are never included.
Profile exported
Wrong password, or the file is damaged
This is not a usable Onion Messenger backup
The file could not be read or saved
Use a profile on one device at a time. If two are online, messages reach only one of them.
Replace this profile?
The current profile, contacts and messages on this device will be lost unless you have exported them.
Replace
Cancel
Like Tor, hides who you talk to. Connecting can take a few minutes and uses more battery. Useful as a second way if Tor fails.
Show names and messages in notifications
When off, notifications only say that a message has arrived. When on, other apps and the notification history may be able to read them.
New message
Messages
Rename
Only you see this name. Leave it empty to use “%1$s” again.
Name
Calls themselves %1$s
Remove contact
Remove %1$s?
The contact and all messages with them are deleted from this device. This cannot be undone. They are not told. To write to you again, they need to send a new request.
There is not enough free space on this device for the files from %1$s.
Send a file
Send this file?
The place, the time, the device and other hidden details are removed from the picture before it is sent.
The file is sent exactly as it is. Documents and videos can contain hidden details, such as your name or a place.
Preparing the file…
Files can be up to %1$s
Not downloaded yet
%1$s of %2$s
No longer available
Download
Open
Save a copy
Here the file is encrypted. A saved copy is not, and the app you open it with can keep it.
Delete file
This file comes from %1$s. Open it only if you were expecting it: files can be harmful, even from people you trust.
No app on this device can open this file
Automatic downloads
Larger files wait until you tap “Download”.
Never
Up to %1$s
Contact requests
People who have your code can ask to be added. They learn nothing until you accept.
No requests
Allow requests from anyone with my code
When off, only people with an invitation can ask.
New contact request
Accept
Decline
Decline all
Block
You already have a contact called %1$s. This request comes with other keys, so it may be from someone else.
Your request is on its way. Messages to %1$s wait until it has been accepted.
Message with the request (optional)
Invited
Unverified
Verified
Files and pictures from unverified contacts are never downloaded or shown unless you ask.
Careful: other keys have turned up for %1$s. Verify this contact again before you trust it.
Invitations
A code that works for one request, within 24 hours. You still decide whether to accept it.
New invitation
Valid until %1$s
Revoke
This invitation is no longer valid
Blocked
Unblock
Verify contact
Compare this number with the one on the phone of %1$s, side by side or on a call. If both are the same, nobody has come between you.
Safety number
Scan their code instead
Mark as verified
Remove verification
We are together
I scanned this code from their own phone. The contact is marked as verified.
Automatic (recommended)
The app asks the Tor Project which bridges work in your country and tries another kind if one does not connect. The request looks like a visit to an ordinary website. The Tor Project and the network that carries it see your IP address, never your messages.
Find bridges automatically
Tor cannot connect
Tor may be blocked where you are. A bridge can get around the block.
Trying other bridges. This can take a few minutes. You can also choose a bridge yourself.
This bridge may be blocked where you are. Try automatic bridges or another kind.
Enter your password
Unlock
Wrong password
Too many attempts. Try again in %1$d s.
Lock and privacy
Password on
No password
App password
Asked when the app opens and after some time in the background. Without it, your profile, contacts, messages and files cannot be decrypted, even from a copy of the phone's storage. If you forget it, everything is lost: nobody can recover it.
Set a password
Change password
Remove password
Current password
New password
The password must differ from the emergency PIN
Ask for the password
As soon as the app is closed
After %1$d min in the background
Lock now
Closes the app and forgets the key. Until the password is entered again, nothing can be read and no messages arrive.
Emergency PIN
Entering this PIN instead of the password erases everything in the app at once: profile, contacts, messages and files. The app then looks newly installed. This cannot be undone, and your contacts are not told.
Set an emergency PIN
Change emergency PIN
Remove emergency PIN
Emergency PIN
Repeat PIN
The PIN must differ from the password
Block screenshots
Also hides the app's content in the list of recent apps.
App icon
How the app appears on the home screen. While it is disguised, notifications show no names or text. The phone's settings still show the real name.
Calculator
Notes
Weather
Open to see what is new
Running in the background
%1$s's app started a new secure session. That happens after the app is reinstalled, moved to another phone or restored from a backup. If %1$s did none of these, someone else may have their keys: ask them in another way.
OK
Disappearing messages
New messages in this chat disappear from both phones after the chosen time: messages you send at once, messages you receive once you have seen them. %1$s is told and can change it too. Nothing stops anyone from taking a picture of a message first.
Off
%1$d minutes
1 hour
1 day
1 week
Messages disappear after %1$s
Hide this chat
The chat leaves the list, and its notifications show no name or text. To see it again, enter the same code in Settings, Lock and privacy, Hidden chats. A forgotten code cannot be recovered.
Code
Repeat code
Hide
Show this chat in the list again
Hidden chats
Enter a code to show the chats hidden under it, until you leave the app for a minute. The app never says whether a code is right.
Show
Hidden chats are shown
Hide again
Emoji
Keyboard
Share the app
Give it to someone, even without internet
Without internet
Sends this app's own installation file, %1$s, with Quick Share, Bluetooth, a chat or whatever else your phone offers. Nothing goes through us, so it also works where the website is blocked.
Send the installation file
For the person who receives it
Open the file and allow the installation when Android asks. Accept it only from someone you trust: a changed file could spy on you. Where possible, compare these numbers with those on the website's download page or on the sender's phone. Android refuses later updates signed with another certificate.
Signing certificate, SHA-256
Installation file %1$s, SHA-256
Calculating…
With internet
The other person scans this code or opens the link, and downloads the app from the website.
Link
The place, the device, the dates and other hidden details are removed from the video before it is sent. The picture and sound are not changed.
Hidden details not removed
The app could not understand this video well enough to remove the place, the device and the dates. It may contain them. Send it only if that does not put anyone at risk.
Send as it is
Erase after wrong passwords
After this many wrong passwords in a row, everything in the app is erased, as with the emergency PIN. The lock screen does not say so, and a slip of the finger counts too.
After %1$d wrong passwords
Never
Pass on your bridges
Where Tor is blocked, the bridges that work for you may work for a friend too. Give them only to people you trust: whoever has them can report them to be blocked.
They appear here once Tor has connected through bridges.
QR code of the bridges
Bridges in use: %1$d
Send to a contact
Sent to %1$s
Use these bridges
Tor will start again with these bridges in place of your current choice. Use them only if you trust the person who sent them: a bridge can see that you use Tor, though not what you do.
Use them
Scan a QR code of bridges
New versions
On
Version %1$s is available
This is version %1$s. The app does not update itself: new versions are installed by hand, as the first time.
Look for new versions
Once a day, the app asks GitHub over Tor which versions are out. GitHub sees a Tor user, not you. Nothing is downloaded.
Not looked yet: waiting for Tor.
Last looked %1$s
Download it from the website or GitHub, or ask someone who has it. Before installing, compare the file and certificate with these numbers. It installs over this version and keeps your data.
The release notes name another signing certificate. Do not install this version: it may not come from us. Android would refuse it as an update anyway.
Download page
Release notes
Take a picture in the app
Take the picture
Switch camera
Picture to send
Cover faces
Looking for faces…
No faces found. Faces in profile or far away may be missed.
Faces covered: %1$d. Faces in profile or far away may be missed.
Drag over anything else to cover it; tap a frame to uncover it. The picture is sent as you see it, without hidden details, and is not saved in the gallery.
Blur
Black
Quick lock
Erase everything in the app now? This cannot be undone.
Erase
Connect a panic app?
%1$s asks to be allowed to start the panic action chosen in this app’s settings. Other apps can only make it close and lock.
Connect
Panic button
Add the “Quick lock” tile to the quick settings, or connect a panic app such as Ripple. Either then does this at once, without opening the app:
Close and lock
Close, lock and disguise as a calculator, unless already disguised
Erase everything (the tile asks first)
Without an app password, closing locks nothing.
No panic app is connected. A panic app connects from its own settings.
Connected panic app: %1$s
Disconnect
If the app is not opened
If you do not open the app for this many days, it can send a message you write now, and erase everything. A notification reminds you a day before. Opening the cover profile does not count.
Never
After %1$d days
Then erase everything
A day after the message, or at once without one. Erasing works also while the app is locked; the message goes out only if your profile was open, without a password or unlocked.
Message to send
Sent to the contacts you choose, as soon as the app is online.
Message
No contacts yet.
Remove message
Reminders
Time to open the app again.
Cover profile
A second, separate profile with its own name, address and contacts, for when you are made to open the app. Typing the cover password instead of yours opens it, and there these settings about passwords and erasing do not appear. While it is open, nothing arrives for your own profile. Someone who knows this app may guess that a cover profile exists.
Set up a cover profile
Start a new one
Delete cover profile
Cover password
Must differ from your password and the emergency PIN
With an app password, the disguised app opens as a working calculator, notes or weather app. To reach your chats, in the calculator type the password as a number and press = (hold = for a password with letters); in the notes, search for it; in the weather, hold the city name and enter it as the city. The emergency PIN and the cover password work there too. A wrong code shows nothing.
Error
Done
Delete
Title
Note
Search notes
No notes
No notes found
New note
Sunny
Partly cloudy
Cloudy
Rain
Showers
Choose a city
Offline · last updated %1$s
City
Set
Set an app password above to make the disguised app open as a working calculator, notes or weather app, rather than straight into your chats.
Voice message
Choose how your voice sounds. It is changed on this phone, before sending; only the changed voice is sent.
Own voice
Woman
Man
Child
Deep
Robot
Makes you hard to recognise for people who do not know you. Not for an expert: a changed pitch can partly be undone, and your accent, way of speaking and words stay. Robot changes the most.
Your own voice is sent. Anyone who knows it, or has a recording of it, can recognise you.
Record
Stop
Recording %1$d:%2$02d
Changing the voice…
Listen
Record again
The microphone could not be used or the voice could not be changed.
Play
Cannot be played
Reply
You
Do not reply
Delete on this phone
Delete for everyone
Delete for everyone?
The message is removed here and, as soon as they can be reached, from their phone too, with its file. What they have already read, copied or saved stays with them, and a changed app could ignore the request.
Message actions
Personal notes
Only for you. Never sent, kept encrypted on this phone, and in a backup only if it includes messages.
Write a note
Add note
Emoji
Save data
Pictures up to 1024 pixels, videos at 360p and 15 frames a second, voice at a lower quality. On mobile data, nothing is downloaded without asking.
Connection check
What may be in the way
Looks at what usually stops messages, using only what Android and the app already know. Nothing is sent to check.
This phone
No network
Switch on Wi-Fi or mobile data. Contacts nearby can still be reached over Bluetooth, if it is on.
Connected to %1$s, but without internet
Android could not reach the internet on this network. A sign-in page, as in hotels and cafés, or a block may be in the way. Open a browser to see, or try another network.
Internet through %1$s
Android’s data saver blocks the app in the background
Messages then arrive only while the app is open. In Android’s settings, allow unrestricted data for Onion Messenger.
Battery optimisation may delay messages
Android may put the app to sleep, and messages then arrive late.
Clock set automatically: %1$s
Clock set by hand: %1$s
If the date or time is wrong by more than about an hour, Tor cannot connect. Check them, and the time zone, or set them to automatic.
Tor has been trying for a long time, so it may be blocked here. Try a bridge.
Tor has been trying for a long time with %1$s. Try another kind of bridge.
No connection is switched on.
Contacts
No contact has been out of reach lately.
Contacts out of reach: %1$d
Their phones may be off or offline. Messages wait and go as soon as they can be reached.
Data
Used by the app since the phone was started: %1$s
Saving data is on: pictures, videos and voice messages are sent smaller still, and on mobile data nothing is downloaded without asking.
Saving data is off. It can be switched on under Data and downloads.
a VPN
Wi-Fi
mobile data
Safety guide
Advice for staying safe
Short advice for staying safe. It is part of the app, so it can be read without internet.
What it protects, and what not
Onion Messenger hides what you write, and who you write to, from the networks in between, and has no server that could hand them over. It cannot protect you from a phone that already has spyware on it, from someone who sees your screen, or from the person you write to, who can copy or photograph anything. It is an experimental beta that nobody has independently audited.
Make sure it is really them
Anyone can use any name. Compare your codes in person, or in a call where you recognise the voice, and mark the contact as verified. If the app warns that a verified contact’s keys have changed, ask them in another way before writing anything sensitive.
Lock the app
Set an app password, and have it asked as soon as the app is closed. An emergency PIN typed instead of the password erases everything. The icon can look like a calculator, notes or weather app, which works as one and opens your chats only for your code.
If your phone may be taken
Use disappearing messages for chats that matter, and delete what you no longer need. Add the Quick lock tile to the quick settings to close the app with one touch. If you may be forced to open the app, a cover profile with harmless contacts opens with a second password. If you may not get your phone back, choose erasing after days without opening the app.
Pictures, videos and voice
Place, device and dates are removed from pictures and most videos before sending, but what they show can still give you away: faces, street signs, windows, uniforms. Cover what is not needed. A changed voice makes you hard to recognise for strangers, but not for an expert, and your words and way of speaking stay.
Not being located
Tor and I2P do not reveal where you are. Direct connections show your internet address to the contact, and are off until you allow them for one person: never allow them for someone you do not fully trust. Wi-Fi and Bluetooth show people nearby that someone uses the app, so switch them on only when you need them.
When the internet is censored
If Tor does not connect, choose automatic bridges or Snowflake in the bridge settings, and open the connection check. Without internet, contacts nearby can still write over Wi-Fi or Bluetooth, and the app and working bridges can be passed from phone to phone.
Getting the app safely
Install it only from the official website, from GitHub, or from someone you trust, and compare the certificate fingerprint shown under Share the app. A copy from anywhere else may have been changed. Keep backups protected by a strong password, and not on the phone itself.
Your phone
Keep Android up to date, use a screen lock, and do not install apps you do not need. Apps that can read the screen, such as keyboards from unknown makers or accessibility tools, can read your messages too.
Data and downloads
Sending pictures, videos and voice
Normal
Pictures up to 1600 pixels, videos at 480p, clear voice. Plenty for a phone screen.
Original
Pictures and videos as they are, only without hidden details. Uses the most data.
It is sent smaller, at the size chosen above.
It is made smaller first, which can take a minute. Keep the chat open meanwhile.
Send original
The video could not be made smaller
This phone could not encode it anew. It can be sent as it is, still without hidden details, but it uses more data.
Photo
Video
Sound on
Sound off
Start recording
Stop recording
Send this video?
Recorded in the app and never saved to the gallery. Place, device and dates are removed before it is sent.
Cover faces in the video
Looking for faces… %1$d%%
Faces found at %1$d of %2$d moments. Faces in profile, turned away or far off may be missed: mark them by hand.
No faces found. Faces in profile, turned away or far off may be missed: mark them by hand.
Slide to check any moment as it will be sent. Drag to cover an area for the whole video; tap a frame to uncover it.
Blur all but one area
Drag over the area to keep clear. Everything else is blurred, and faces in it are still covered.
Smallest
Pictures up to 800 pixels, videos at 240p and 12 frames a second, voice at the lowest quality, for slow, blocked or costly connections. On mobile data, nothing is downloaded without asking.
About %1$s
Call
Calls need the microphone. You can allow it in Android's settings for the app.
Calling…
Ringing…
Incoming call
Answer
Decline
Hang up
Mute
Speaker
Over %1$s
local Wi-Fi
the internet
Call ended
Declined
Busy
No answer
Not reachable now
Connection lost
Missed call
Calls
Call in progress
Call in progress
Who is calling shows in the app.
Voice: %1$s
Outgoing call
Cancelled
What the other person sees
Looking for faces…
Without the camera, the other person only hears you.
Turn camera on
Turn camera off
Switch camera
Faces: %1$s
Blur all but the middle
Faces turned away or far off may be missed. Your picture in the corner is exactly what is sent.
Not covered
Add a file or picture
Camera
Switch'''
T['de']='''Zurück
Deine Daten können nicht geöffnet werden
Der verschlüsselte Speicher auf diesem Gerät konnte nicht gelesen werden. Es wurde nichts gelöscht oder überschrieben.
Willkommen bei Onion Messenger
Nachrichten gehen direkt von Gerät zu Gerät. Es gibt kein Konto und keinen Server. Wähle den Namen, den deine Kontakte sehen.
Dies ist eine experimentelle Beta, die nicht unabhängig geprüft wurde. Verlass dich nicht darauf, wenn deine Sicherheit von Geheimhaltung abhängt.
Dein Name
Profil erstellen
WLAN
Bluetooth
Direkte IP
Aus
Verbindung wird hergestellt: %1$d %%
Kein Netzwerk
An
Schalte Bluetooth ein und erlaube den Zugriff
Auf diesem Gerät nicht unterstützt
Fehler: %1$s
Du bist offline
Verbinden
Trennen
Alle Verbindungen sind in den Einstellungen ausgeschaltet
Einstellungen
Noch keine Kontakte
Teile deinen Code oder füge den einer anderen Person hinzu. Ihr könnt euch schreiben, sobald die Anfrage angenommen wurde.
Mein Code
Kontakt hinzufügen
Noch keine Nachrichten
Du: %1$s
Lass deinen Kontakt diesen Code scannen oder sende ihn über einen Weg, dem ihr beide vertraut.
Du hast noch keine Adresse. Bis Tor oder I2P zum ersten Mal verbunden war, funktioniert dieser Code nur in der Nähe, über WLAN oder Bluetooth.
QR-Code mit deinem Kontaktcode
Deine Adresse
Schlüssel-Fingerabdruck
Kopieren
Teilen
Onion-Messenger-Kontaktcode
Meine IP-Adresse einschließen
Wer diesen Code sieht, erfährt deine IP-Adresse.
QR-Code scannen
Richte die Kamera auf den Code deines Kontakts
Kontaktcode
Das ist kein gültiger Kontaktcode
Das ist dein eigener Code
Dieser Kontakt nutzt nur Verbindungen, die diese Version nicht unterstützt
Wenn dieser Code nicht direkt vom Bildschirm deines Kontakts stammt, vergleicht den Fingerabdruck miteinander.
Nachricht
Senden
Wartet
Zugestellt
Sag Hallo zu %1$s
%1$s ist gerade nicht erreichbar. Wartende Nachrichten werden automatisch gesendet.
%1$s hat deine Nachrichten nicht angenommen. Wurde dein Code dort schon hinzugefügt?
Die Schlüssel an dieser Adresse gehören nicht zu %1$s. Es wurde nichts gesendet. Bitte um einen neuen Code.
Diese Nachricht ist zu lang
Kontaktdetails
Adressen
Keine bekannt
Direkte Verbindung erlauben
Schneller als Tor, aber du und %1$s seht gegenseitig eure IP-Adresse. Ihr müsst es beide erlauben.
Verbindungen
Verbirgt, wo du bist und mit wem du sprichst. Empfohlen.
Findet Kontakte im selben Netzwerk, auch ohne Internet. Andere im Netzwerk können sehen, dass du diese App nutzt.
Findet Kontakte im Umkreis weniger Meter, auch ohne Internet. Personen in der Nähe können sehen, dass jemand diese App nutzt.
Verbindet über das Internet ohne Tor, nur mit Kontakten, denen du es erlaubst. Sie und die Netzbetreiber können deine IP-Adresse sehen.
Port
Öffentliche Adresse (optional)
Ausfüllen, wenn dein Router Port %1$s an dieses Gerät weiterleitet.
Speichern
Tor-Brücke
Nutze eine Brücke, wenn Tor bei dir blockiert wird.
Keine Brücke
Integriertes obfs4
Integriertes Snowflake
Eigene Brücken
Brücken, eine pro Zeile
Du bekommst sie auf bridges.torproject.org oder von @GetBridgesBot auf Telegram.
Das ist keine gültige Brücke
Sprache
Systemstandard
Onion Messenger läuft
Deine Kontakte können dich erreichen
Verbindung
Wird angezeigt, solange deine Kontakte dich erreichen können
Chats
Profil
Bild, Schlüssel und Sicherung
Bild auswählen
Entfernen
Deine Kontakte sehen dieses Bild. Es wird ihnen verschlüsselt gesendet.
Deine Kontakte sehen diesen Namen. Er wird ihnen verschlüsselt gesendet.
Betrieb im Hintergrund
Nachrichten kommen direkt vom anderen Telefon, deshalb muss diese App erreichbar bleiben. Android kann sie zum Stromsparen in den Ruhezustand versetzen. Dann kommen Nachrichten spät oder gar nicht an. Aktiv zu bleiben verbraucht etwas mehr Akku.
Die App darf aktiv bleiben
Android kann die App in den Ruhezustand versetzen
Aktiv bleiben lassen
Auf Samsung-Telefonen
Samsung versetzt Apps zusätzlich nach eigenen Regeln in den Ruhezustand. Öffne in den Akkueinstellungen die Grenzen der Hintergrundnutzung und füge Onion Messenger zu den Apps hinzu, die nie in den Ruhezustand versetzt werden.
Akkueinstellungen öffnen
Weiter
Sicherung
Profil exportieren oder importieren
Profil exportieren
Speichert Schlüssel, Namen, Bild, Kontakte, Einstellungen sowie Tor- und I2P-Adresse in einer verschlüsselten Datei. Wer die Datei und das Passwort hat, kann sie lesen und sich als du ausgeben.
Profil importieren
Öffnet eine mit „Profil exportieren“ erstellte Datei. Sie ersetzt das Profil auf diesem Gerät.
Datei auswählen
Passwort
Mindestens %1$s Zeichen. Ein vergessenes Passwort lässt sich nicht wiederherstellen.
Passwort wiederholen
Die Passwörter stimmen nicht überein
Nachrichten einschließen
Ausschalten, um nur Profil und Kontakte zu speichern. Dateien sind nie enthalten.
Profil exportiert
Falsches Passwort oder beschädigte Datei
Das ist keine verwendbare Onion-Messenger-Sicherung
Die Datei konnte nicht gelesen oder gespeichert werden
Verwende ein Profil immer nur auf einem Gerät. Sind zwei online, kommen Nachrichten nur auf einem an.
Dieses Profil ersetzen?
Das aktuelle Profil, die Kontakte und die Nachrichten auf diesem Gerät gehen verloren, wenn du sie nicht exportiert hast.
Ersetzen
Abbrechen
Verbirgt wie Tor, mit wem du sprichst. Das Verbinden kann einige Minuten dauern und mehr Akku brauchen. Nützlich als zweiter Weg, falls Tor ausfällt.
Namen und Nachrichten in Benachrichtigungen zeigen
Wenn aus, melden Benachrichtigungen nur, dass eine Nachricht da ist. Wenn an, können andere Apps und der Benachrichtigungsverlauf sie möglicherweise lesen.
Neue Nachricht
Nachrichten
Umbenennen
Nur du siehst diesen Namen. Lass das Feld leer, um wieder „%1$s“ zu verwenden.
Name
Nennt sich %1$s
Kontakt entfernen
%1$s entfernen?
Der Kontakt und alle Nachrichten mit ihm werden von diesem Gerät gelöscht. Das lässt sich nicht rückgängig machen. Der Kontakt erfährt nichts davon. Um dir wieder zu schreiben, muss er eine neue Anfrage senden.
Auf diesem Gerät ist nicht genug Speicherplatz für die Dateien von %1$s frei.
Datei senden
Diese Datei senden?
Ort, Zeit, Gerät und andere versteckte Angaben werden vor dem Senden aus dem Bild entfernt.
Die Datei wird genau so gesendet, wie sie ist. Dokumente und Videos können versteckte Angaben enthalten, etwa deinen Namen oder einen Ort.
Datei wird vorbereitet…
Dateien dürfen bis zu %1$s groß sein
Noch nicht heruntergeladen
%1$s von %2$s
Nicht mehr verfügbar
Herunterladen
Öffnen
Kopie speichern
Hier ist die Datei verschlüsselt. Eine gespeicherte Kopie ist es nicht, und die App, mit der du sie öffnest, kann sie behalten.
Datei löschen
Diese Datei kommt von %1$s. Öffne sie nur, wenn du sie erwartet hast: Dateien können schädlich sein, auch von Menschen, denen du vertraust.
Keine App auf diesem Gerät kann diese Datei öffnen
Automatische Downloads
Größere Dateien warten, bis du auf „Herunterladen“ tippst.
Nie
Bis zu %1$s
Kontaktanfragen
Wer deinen Code hat, kann anfragen. Bis du annimmst, erfährt die Person nichts.
Keine Anfragen
Anfragen von allen mit meinem Code erlauben
Wenn aus, können nur Personen mit einer Einladung anfragen.
Neue Kontaktanfrage
Annehmen
Ablehnen
Alle ablehnen
Blockieren
Du hast schon einen Kontakt namens %1$s. Diese Anfrage kommt mit anderen Schlüsseln, also vielleicht von jemand anderem.
Deine Anfrage ist unterwegs. Nachrichten an %1$s warten, bis sie angenommen wurde.
Nachricht zur Anfrage (optional)
Eingeladen
Nicht verifiziert
Verifiziert
Dateien und Bilder von nicht verifizierten Kontakten werden nie ungefragt geladen oder angezeigt.
Vorsicht: Für %1$s sind andere Schlüssel aufgetaucht. Verifiziere diesen Kontakt erneut, bevor du ihm vertraust.
Einladungen
Ein Code, der 24 Stunden lang für eine einzige Anfrage gilt. Ob du sie annimmst, entscheidest weiterhin du.
Neue Einladung
Gültig bis %1$s
Widerrufen
Diese Einladung ist nicht mehr gültig
Blockiert
Blockierung aufheben
Kontakt verifizieren
Vergleiche diese Nummer mit der auf dem Telefon von %1$s, nebeneinander oder am Telefon. Sind beide gleich, steht niemand zwischen euch.
Sicherheitsnummer
Stattdessen Code scannen
Als verifiziert markieren
Verifizierung entfernen
Wir sind zusammen
Ich habe diesen Code direkt vom Telefon der Person gescannt. Der Kontakt wird als verifiziert markiert.
Automatisch (empfohlen)
Die App fragt das Tor-Projekt, welche Brücken in deinem Land funktionieren, und versucht eine andere Art, wenn eine keine Verbindung bekommt. Die Anfrage sieht aus wie der Besuch einer gewöhnlichen Website. Das Tor-Projekt und das Netz, das sie überträgt, sehen deine IP-Adresse, nie deine Nachrichten.
Brücken automatisch finden
Tor kann keine Verbindung herstellen
Tor wird bei dir vielleicht blockiert. Eine Brücke kann die Sperre umgehen.
Andere Brücken werden versucht. Das kann einige Minuten dauern. Du kannst auch selbst eine Brücke wählen.
Diese Brücke wird bei dir vielleicht blockiert. Versuche automatische Brücken oder eine andere Art.
Gib dein Passwort ein
Entsperren
Falsches Passwort
Zu viele Versuche. Versuche es in %1$d s erneut.
Sperre und Privatsphäre
Passwort an
Kein Passwort
App-Passwort
Wird beim Öffnen der App und nach einiger Zeit im Hintergrund abgefragt. Ohne es lassen sich Profil, Kontakte, Nachrichten und Dateien nicht entschlüsseln, auch nicht aus einer Kopie des Telefonspeichers. Wenn du es vergisst, ist alles verloren: Niemand kann es wiederherstellen.
Passwort festlegen
Passwort ändern
Passwort entfernen
Aktuelles Passwort
Neues Passwort
Das Passwort muss sich von der Notfall-PIN unterscheiden
Passwort abfragen
Sobald die App geschlossen wird
Nach %1$d min im Hintergrund
Jetzt sperren
Schließt die App und vergisst den Schlüssel. Bis das Passwort erneut eingegeben wird, ist nichts lesbar und es kommen keine Nachrichten an.
Notfall-PIN
Wer diese PIN statt des Passworts eingibt, löscht sofort alles in der App: Profil, Kontakte, Nachrichten und Dateien. Danach sieht die App wie neu installiert aus. Das lässt sich nicht rückgängig machen, und deine Kontakte erfahren nichts davon.
Notfall-PIN festlegen
Notfall-PIN ändern
Notfall-PIN entfernen
Notfall-PIN
PIN wiederholen
Die PIN muss sich vom Passwort unterscheiden
Screenshots blockieren
Verbirgt den Inhalt der App auch in der Liste der zuletzt verwendeten Apps.
App-Symbol
Wie die App auf dem Startbildschirm erscheint. Solange sie getarnt ist, zeigen Benachrichtigungen keine Namen und keinen Text. In den Einstellungen des Telefons steht weiterhin der echte Name.
Rechner
Notizen
Wetter
Öffnen, um Neues zu sehen
Läuft im Hintergrund
Die App von %1$s hat eine neue sichere Sitzung begonnen. Das geschieht, wenn die App neu installiert, auf ein anderes Telefon übertragen oder aus einer Sicherung wiederhergestellt wird. Wenn %1$s nichts davon getan hat, hat womöglich jemand anderes die Schlüssel: Fragen Sie auf anderem Weg nach.
OK
Selbstlöschende Nachrichten
Neue Nachrichten in diesem Chat verschwinden nach der gewählten Zeit von beiden Telefonen: gesendete sofort ab dem Senden, empfangene ab dem Lesen. %1$s wird informiert und kann die Zeit ebenfalls ändern. Niemand wird daran gehindert, eine Nachricht vorher zu fotografieren.
Aus
%1$d Minuten
1 Stunde
1 Tag
1 Woche
Nachrichten verschwinden nach %1$s
Diesen Chat verbergen
Der Chat verschwindet aus der Liste, und seine Benachrichtigungen zeigen weder Namen noch Text. Um ihn wieder zu sehen, geben Sie denselben Code unter Einstellungen, Sperre und Privatsphäre, Verborgene Chats ein. Ein vergessener Code lässt sich nicht wiederherstellen.
Code
Code wiederholen
Verbergen
Diesen Chat wieder in der Liste zeigen
Verborgene Chats
Geben Sie einen Code ein, um die darunter verborgenen Chats zu zeigen, bis Sie die App für eine Minute verlassen. Die App sagt nie, ob ein Code richtig ist.
Zeigen
Verborgene Chats werden gezeigt
Wieder verbergen
Emoji
Tastatur
App weitergeben
Auch ohne Internet an jemanden weitergeben
Ohne Internet
Sendet die Installationsdatei dieser App, %1$s, per Quick Share, Bluetooth, Chat oder was Ihr Telefon sonst anbietet. Nichts läuft über uns, daher klappt es auch, wo die Website gesperrt ist.
Installationsdatei senden
Für die Person, die sie erhält
Öffnen Sie die Datei und erlauben Sie die Installation, wenn Android fragt. Nehmen Sie sie nur von jemandem an, dem Sie vertrauen: Eine veränderte Datei könnte Sie ausspionieren. Vergleichen Sie, wenn möglich, diese Zahlen mit denen auf der Download-Seite der Website oder auf dem Telefon des Absenders. Android lehnt spätere Updates ab, die mit einem anderen Zertifikat signiert sind.
Signaturzertifikat, SHA-256
Installationsdatei %1$s, SHA-256
Wird berechnet…
Mit Internet
Die andere Person scannt diesen Code oder öffnet den Link und lädt die App von der Website.
Link
Ort, Gerät, Daten und andere versteckte Angaben werden vor dem Senden aus dem Video entfernt. Bild und Ton bleiben unverändert.
Versteckte Angaben nicht entfernt
Die App konnte dieses Video nicht gut genug lesen, um Ort, Gerät und Daten zu entfernen. Es kann sie enthalten. Senden Sie es nur, wenn das niemanden gefährdet.
So senden, wie es ist
Nach falschen Passwörtern löschen
Nach so vielen falschen Passwörtern in Folge wird alles in der App gelöscht, wie mit dem Notfall-PIN. Der Sperrbildschirm sagt das nicht, und auch ein Vertipper zählt.
Nach %1$d falschen Passwörtern
Nie
Brücken weitergeben
Wo Tor gesperrt ist, funktionieren Ihre Brücken vielleicht auch für Freunde. Geben Sie sie nur Menschen, denen Sie vertrauen: Wer sie hat, kann sie zum Sperren melden.
Sie erscheinen hier, sobald Tor über Brücken verbunden ist.
QR-Code der Brücken
Brücken in Verwendung: %1$d
An einen Kontakt senden
An %1$s gesendet
Diese Brücken verwenden
Tor startet neu mit diesen Brücken anstelle Ihrer bisherigen Wahl. Verwenden Sie sie nur, wenn Sie dem Absender vertrauen: Eine Brücke sieht, dass Sie Tor nutzen, aber nicht, was Sie tun.
Verwenden
QR-Code mit Brücken scannen
Neue Versionen
Ein
Version %1$s ist verfügbar
Dies ist Version %1$s. Die App aktualisiert sich nicht selbst: Neue Versionen werden von Hand installiert, wie beim ersten Mal.
Nach neuen Versionen suchen
Einmal am Tag fragt die App GitHub über Tor, welche Versionen erschienen sind. GitHub sieht einen Tor-Nutzer, nicht Sie. Nichts wird heruntergeladen.
Noch nicht gesucht: Warten auf Tor.
Zuletzt gesucht %1$s
Laden Sie sie von der Website oder GitHub, oder fragen Sie jemanden, der sie hat. Vergleichen Sie vor der Installation Datei und Zertifikat mit diesen Zahlen. Sie wird über diese Version installiert und behält Ihre Daten.
Die Versionshinweise nennen ein anderes Signaturzertifikat. Installieren Sie diese Version nicht: Sie stammt vielleicht nicht von uns. Android würde sie als Update ohnehin ablehnen.
Download-Seite
Versionshinweise
Ein Foto in der App aufnehmen
Foto aufnehmen
Kamera wechseln
Zu sendendes Foto
Gesichter verdecken
Gesichter werden gesucht…
Keine Gesichter gefunden. Gesichter im Profil oder in der Ferne können übersehen werden.
Verdeckte Gesichter: %1$d. Gesichter im Profil oder in der Ferne können übersehen werden.
Ziehe über alles andere, um es zu verdecken; tippe auf einen Rahmen, um ihn aufzuheben. Das Foto wird gesendet, wie du es siehst, ohne versteckte Angaben, und nicht in der Galerie gespeichert.
Unscharf
Schwarz
Schnellsperre
Jetzt alles in der App löschen? Das lässt sich nicht rückgängig machen.
Löschen
Panik-App verbinden?
%1$s möchte die in den Einstellungen dieser App gewählte Panik-Aktion auslösen dürfen. Andere Apps können sie nur schließen und sperren.
Verbinden
Panikknopf
Füge die Kachel „Schnellsperre“ zu den Schnelleinstellungen hinzu oder verbinde eine Panik-App wie Ripple. Beide tun dann sofort Folgendes, ohne die App zu öffnen:
Schließen und sperren
Schließen, sperren und als Rechner tarnen, falls noch nicht getarnt
Alles löschen (die Kachel fragt vorher)
Ohne App-Passwort sperrt das Schließen nichts.
Keine Panik-App verbunden. Eine Panik-App verbindet sich über ihre eigenen Einstellungen.
Verbundene Panik-App: %1$s
Trennen
Wenn die App nicht geöffnet wird
Öffnest du die App so viele Tage nicht, kann sie eine Nachricht senden, die du jetzt schreibst, und alles löschen. Einen Tag vorher erinnert dich eine Benachrichtigung. Das Öffnen des Tarnprofils zählt nicht.
Nie
Nach %1$d Tagen
Dann alles löschen
Einen Tag nach der Nachricht, oder sofort ohne Nachricht. Löschen geht auch bei gesperrter App; die Nachricht geht nur hinaus, wenn dein Profil offen war, ohne Passwort oder entsperrt.
Zu sendende Nachricht
Wird an die gewählten Kontakte gesendet, sobald die App online ist.
Nachricht
Noch keine Kontakte.
Nachricht entfernen
Erinnerungen
Zeit, die App wieder zu öffnen.
Tarnprofil
Ein zweites, getrenntes Profil mit eigenem Namen, eigener Adresse und eigenen Kontakten, für den Fall, dass du gezwungen wirst, die App zu öffnen. Das Tarnpasswort statt deines öffnet es, und dort erscheinen diese Einstellungen zu Passwörtern und Löschen nicht. Solange es offen ist, kommt für dein eigenes Profil nichts an. Wer diese App kennt, kann vermuten, dass es ein Tarnprofil gibt.
Tarnprofil einrichten
Neu anfangen
Tarnprofil löschen
Tarnpasswort
Muss sich von deinem Passwort und der Notfall-PIN unterscheiden
Mit App-Passwort öffnet sich die getarnte App als funktionierender Rechner, Notizen oder Wetter. Zu deinen Chats: im Rechner das Passwort als Zahl eingeben und = drücken (= halten für ein Passwort mit Buchstaben); in den Notizen danach suchen; beim Wetter den Stadtnamen halten und es als Stadt eingeben. Notfall-PIN und Tarnpasswort funktionieren dort auch. Ein falscher Code zeigt nichts.
Fehler
Fertig
Löschen
Titel
Notiz
Notizen durchsuchen
Keine Notizen
Keine Notizen gefunden
Neue Notiz
Sonnig
Teilweise bewölkt
Bewölkt
Regen
Schauer
Stadt wählen
Offline · zuletzt aktualisiert %1$s
Stadt
Übernehmen
Lege oben ein App-Passwort fest, damit sich die getarnte App als funktionierender Rechner, Notizen oder Wetter öffnet statt direkt mit deinen Chats.
Sprachnachricht
Wähle, wie deine Stimme klingt. Sie wird auf diesem Telefon verändert, vor dem Senden; nur die veränderte Stimme wird gesendet.
Eigene Stimme
Frau
Mann
Kind
Tief
Roboter
Macht dich für Menschen, die dich nicht kennen, schwer erkennbar. Nicht gegen Fachleute: Eine veränderte Tonhöhe lässt sich teilweise rückgängig machen, und Akzent, Sprechweise und Worte bleiben. Roboter verändert am meisten.
Deine eigene Stimme wird gesendet. Wer sie kennt oder eine Aufnahme davon hat, kann dich erkennen.
Aufnehmen
Stopp
Aufnahme %1$d:%2$02d
Stimme wird verändert…
Anhören
Neu aufnehmen
Das Mikrofon konnte nicht verwendet oder die Stimme nicht verändert werden.
Abspielen
Kann nicht abgespielt werden
Antworten
Du
Nicht antworten
Auf diesem Telefon löschen
Für alle löschen
Für alle löschen?
Die Nachricht wird hier entfernt und, sobald die Person erreichbar ist, auch von deren Telefon, samt Datei. Was sie schon gelesen, kopiert oder gespeichert hat, bleibt ihr, und eine veränderte App könnte die Bitte ignorieren.
Aktionen für die Nachricht
Persönliche Notizen
Nur für dich. Nie gesendet, verschlüsselt auf diesem Telefon gespeichert und in einer Sicherung nur, wenn sie die Nachrichten enthält.
Notiz schreiben
Notiz hinzufügen
Emoji
Daten sparen
Bilder bis 1024 Pixel, Videos in 360p mit 15 Bildern pro Sekunde, Stimme in geringerer Qualität. Über mobile Daten wird nichts ohne Nachfrage heruntergeladen.
Verbindungsprüfung
Was im Weg sein kann
Prüft, was Nachrichten meistens aufhält, nur mit dem, was Android und die App schon wissen. Zum Prüfen wird nichts gesendet.
Dieses Telefon
Kein Netz
Schalte WLAN oder mobile Daten ein. Kontakte in der Nähe sind über Bluetooth trotzdem erreichbar, wenn es an ist.
Mit %1$s verbunden, aber ohne Internet
Android konnte in diesem Netz das Internet nicht erreichen. Eine Anmeldeseite wie in Hotels und Cafés oder eine Sperre könnte im Weg sein. Öffne einen Browser, um es zu sehen, oder versuche ein anderes Netz.
Internet über %1$s
Der Datensparmodus von Android blockiert die App im Hintergrund
Nachrichten kommen dann nur an, solange die App offen ist. Erlaube Onion Messenger in den Android-Einstellungen uneingeschränkte Datennutzung.
Die Akku-Optimierung kann Nachrichten verzögern
Android kann die App schlafen legen, und Nachrichten kommen dann spät an.
Uhr automatisch gestellt: %1$s
Uhr von Hand gestellt: %1$s
Wenn Datum oder Uhrzeit um mehr als etwa eine Stunde falsch sind, kann Tor sich nicht verbinden. Prüfe sie und die Zeitzone, oder stelle sie auf automatisch.
Tor versucht es schon lange, vielleicht ist es hier gesperrt. Versuche eine Brücke.
Tor versucht es schon lange mit %1$s. Versuche eine andere Art von Brücke.
Keine Verbindung ist eingeschaltet.
Kontakte
In letzter Zeit war kein Kontakt unerreichbar.
Unerreichbare Kontakte: %1$d
Ihre Telefone sind vielleicht aus oder offline. Nachrichten warten und gehen los, sobald sie erreichbar sind.
Daten
Von der App seit dem Start des Telefons verbraucht: %1$s
Daten sparen ist an: Bilder, Videos und Sprachnachrichten werden noch kleiner gesendet, und über mobile Daten wird nichts ohne Nachfrage heruntergeladen.
Daten sparen ist aus. Es lässt sich unter Daten und Downloads einschalten.
ein VPN
WLAN
mobile Daten
Sicherheitsratgeber
Ratschläge, um sicher zu bleiben
Kurze Ratschläge, um sicher zu bleiben. Sie gehören zur App und lassen sich ohne Internet lesen.
Was sie schützt und was nicht
Onion Messenger verbirgt, was du schreibst und wem, vor den Netzen dazwischen, und hat keinen Server, der es herausgeben könnte. Es schützt dich nicht vor einem Telefon, auf dem schon Spionagesoftware ist, vor jemandem, der deinen Bildschirm sieht, oder vor der Person, der du schreibst: Sie kann alles kopieren oder fotografieren. Es ist eine experimentelle Beta, die niemand unabhängig geprüft hat.
Sicher sein, dass sie es wirklich sind
Jeder kann jeden Namen benutzen. Vergleicht eure Codes persönlich oder in einem Anruf, in dem du die Stimme erkennst, und markiere den Kontakt als verifiziert. Warnt die App, dass sich die Schlüssel eines verifizierten Kontakts geändert haben, frage auf anderem Weg nach, bevor du etwas Heikles schreibst.
Die App sperren
Lege ein App-Passwort fest und lass es abfragen, sobald die App geschlossen wird. Eine Notfall-PIN statt des Passworts löscht alles. Das Symbol kann wie ein Taschenrechner, Notizen oder Wetter aussehen; die App funktioniert dann so und öffnet die Chats nur mit deinem Code.
Wenn dir das Telefon abgenommen werden könnte
Nutze verschwindende Nachrichten für wichtige Chats und lösche, was du nicht mehr brauchst. Füge die Kachel Schnellsperre zu den Schnelleinstellungen hinzu, um die App mit einer Berührung zu schließen. Wenn du gezwungen werden könntest, die App zu öffnen, öffnet ein Tarnprofil mit harmlosen Kontakten mit einem zweiten Passwort. Wenn du dein Telefon vielleicht nicht zurückbekommst, wähle das Löschen nach Tagen ohne Öffnen.
Bilder, Videos und Stimme
Ort, Gerät und Daten werden vor dem Senden aus Bildern und den meisten Videos entfernt, aber was sie zeigen, kann dich trotzdem verraten: Gesichter, Straßenschilder, Fenster, Uniformen. Decke ab, was nicht nötig ist. Eine veränderte Stimme macht dich für Fremde schwer erkennbar, aber nicht für Fachleute, und deine Worte und Sprechweise bleiben.
Nicht geortet werden
Tor und I2P verraten nicht, wo du bist. Direkte Verbindungen zeigen dem Kontakt deine Internetadresse und sind aus, bis du sie für eine Person erlaubst: Erlaube sie nie jemandem, dem du nicht völlig vertraust. WLAN und Bluetooth zeigen Menschen in der Nähe, dass jemand die App nutzt; schalte sie nur ein, wenn du sie brauchst.
Wenn das Internet zensiert wird
Wenn Tor keine Verbindung bekommt, wähle in den Brücken-Einstellungen automatische Brücken oder Snowflake und öffne die Verbindungsprüfung. Ohne Internet können Kontakte in der Nähe weiter über WLAN oder Bluetooth schreiben, und die App und funktionierende Brücken lassen sich von Telefon zu Telefon weitergeben.
Die App sicher bekommen
Installiere sie nur von der offiziellen Website, von GitHub oder von jemandem, dem du vertraust, und vergleiche den Zertifikat-Fingerabdruck unter App weitergeben. Eine Kopie von anderswo könnte verändert sein. Schütze Sicherungen mit einem starken Passwort und bewahre sie nicht auf dem Telefon selbst auf.
Dein Telefon
Halte Android aktuell, nutze eine Displaysperre und installiere keine Apps, die du nicht brauchst. Apps, die den Bildschirm lesen können, etwa Tastaturen unbekannter Hersteller oder Bedienungshilfen, können auch deine Nachrichten lesen.
Daten und Downloads
Senden von Bildern, Videos und Stimme
Normal
Bilder bis 1600 Pixel, Videos in 480p, klare Stimme. Reicht für einen Telefonbildschirm.
Original
Bilder und Videos so, wie sie sind, nur ohne versteckte Angaben. Verbraucht am meisten Daten.
Es wird kleiner gesendet, in der oben gewählten Größe.
Es wird erst verkleinert, was eine Minute dauern kann. Lass den Chat so lange offen.
Original senden
Das Video ließ sich nicht verkleinern
Dieses Telefon konnte es nicht neu kodieren. Es lässt sich so senden, wie es ist, weiterhin ohne versteckte Angaben, verbraucht aber mehr Daten.
Foto
Video
Ton an
Ton aus
Aufnahme starten
Aufnahme beenden
Dieses Video senden?
Im App aufgenommen und nie in der Galerie gespeichert. Ort, Gerät und Daten werden vor dem Senden entfernt.
Gesichter im Video verdecken
Suche nach Gesichtern … %1$d %%
Gesichter an %1$d von %2$d Stellen gefunden. Gesichter im Profil, abgewandt oder weit weg können fehlen: markiere sie von Hand.
Keine Gesichter gefunden. Gesichter im Profil, abgewandt oder weit weg können fehlen: markiere sie von Hand.
Schieben, um jede Stelle so zu prüfen, wie sie gesendet wird. Ziehen, um einen Bereich im ganzen Video zu verdecken; einen Rahmen antippen, um ihn freizugeben.
Alles außer einem Bereich verwischen
Ziehe über den Bereich, der klar bleiben soll. Alles andere wird verwischt, Gesichter darin bleiben verdeckt.
Am kleinsten
Bilder bis 800 Pixel, Videos mit 240p und 12 Bildern pro Sekunde, Sprache in niedrigster Qualität, für langsame, gesperrte oder teure Verbindungen. Über mobile Daten wird nichts ohne Nachfrage heruntergeladen.
Etwa %1$s
Anrufen
Anrufe brauchen das Mikrofon. Du kannst es in den Android-Einstellungen der App erlauben.
Wird angerufen …
Klingelt …
Eingehender Anruf
Annehmen
Ablehnen
Auflegen
Stumm
Lautsprecher
Über %1$s
lokales WLAN
das Internet
Anruf beendet
Abgelehnt
Besetzt
Keine Antwort
Gerade nicht erreichbar
Verbindung verloren
Verpasster Anruf
Anrufe
Laufender Anruf
Anruf läuft
Wer anruft, siehst du in der App.
Stimme: %1$s
Ausgehender Anruf
Abgebrochen
Was die andere Person sieht
Gesichter werden gesucht …
Ohne Kamera hört dich die andere Person nur.
Kamera einschalten
Kamera ausschalten
Kamera wechseln
Gesichter: %1$s
Alles außer der Mitte verwischen
Abgewandte oder weit entfernte Gesichter können übersehen werden. Dein Bild in der Ecke ist genau das, was gesendet wird.
Nicht verdeckt
Datei oder Bild hinzufügen
Kamera
Wechseln'''
T['fr']='''Retour
Impossible d'ouvrir vos données
Le stockage chiffré de cet appareil n'a pas pu être lu. Rien n'a été supprimé ni remplacé.
Bienvenue dans Onion Messenger
Les messages vont directement d'un appareil à l'autre. Il n'y a ni compte ni serveur. Choisissez le nom que verront vos contacts.
Ceci est une bêta expérimentale, qui n'a pas fait l'objet d'un audit indépendant. Ne vous y fiez pas si votre sécurité dépend du secret.
Votre nom
Créer le profil
Wi-Fi
Bluetooth
IP directe
Désactivé
Connexion : %1$d %%
Aucun réseau
Activé
Activez le Bluetooth et autorisez l'accès
Non pris en charge sur cet appareil
Erreur : %1$s
Vous êtes hors ligne
Se connecter
Se déconnecter
Toutes les connexions sont désactivées dans les paramètres
Paramètres
Aucun contact
Partagez votre code ou ajoutez celui d'une autre personne. Vous pourrez vous écrire dès que la demande sera acceptée.
Mon code
Ajouter un contact
Aucun message
Vous : %1$s
Faites scanner ce code à votre contact, ou envoyez-le par un moyen auquel vous faites tous deux confiance.
Vous n'avez pas encore d'adresse. Tant que Tor ou I2P ne s'est pas connecté une première fois, ce code ne fonctionne qu'à proximité, par Wi-Fi ou Bluetooth.
Code QR contenant votre code de contact
Votre adresse
Empreinte des clés
Copier
Partager
Code de contact Onion Messenger
Inclure mon adresse IP
Toute personne qui voit ce code connaîtra votre adresse IP.
Scanner un code QR
Pointez l'appareil photo vers le code de votre contact
Code de contact
Ce code de contact n'est pas valide
C'est votre propre code
Ce contact n'utilise que des connexions que cette version ne prend pas en charge
Si ce code ne vient pas directement de l'écran de votre contact, comparez l'empreinte ensemble.
Message
Envoyer
En attente
Remis
Dites bonjour à %1$s
%1$s est injoignable pour le moment. Les messages en attente seront envoyés automatiquement.
%1$s n'a pas accepté vos messages. Votre code a-t-il bien été ajouté ?
Les clés trouvées à cette adresse n'appartiennent pas à %1$s. Rien n'a été envoyé. Demandez un nouveau code.
Ce message est trop long
Détails du contact
Adresses
Aucune connue
Autoriser la connexion directe
Plus rapide que Tor, mais %1$s et vous verrez vos adresses IP respectives. Vous devez tous deux l'autoriser.
Connexions
Masque où vous êtes et à qui vous parlez. Recommandé.
Trouve les contacts sur le même réseau, même sans Internet. Les autres personnes du réseau peuvent voir que vous utilisez cette application.
Trouve les contacts à quelques mètres, même sans Internet. Les personnes proches peuvent voir que quelqu'un utilise cette application.
Connexion par Internet sans Tor, uniquement avec les contacts que vous autorisez. Eux et les opérateurs réseau peuvent voir votre adresse IP.
Port
Adresse publique (facultatif)
À remplir si votre routeur redirige le port %1$s vers cet appareil.
Enregistrer
Pont Tor
Utilisez un pont si Tor est bloqué là où vous êtes.
Aucun pont
obfs4 intégré
Snowflake intégré
Mes propres ponts
Ponts, un par ligne
Obtenez-les sur bridges.torproject.org ou auprès de @GetBridgesBot sur Telegram.
Ce pont n'est pas valide
Langue
Langue du système
Onion Messenger est actif
Vos contacts peuvent vous joindre
Connexion
Affiché tant que vos contacts peuvent vous joindre
Discussions
Profil
Photo, clés et sauvegarde
Choisir une image
Supprimer
Vos contacts voient cette image. Elle leur est envoyée chiffrée.
Vos contacts voient ce nom. Il leur est envoyé chiffré.
Fonctionnement en arrière-plan
Les messages viennent directement de l'autre téléphone : cette application doit donc rester joignable. Android peut la mettre en veille pour économiser la batterie, et les messages arrivent alors en retard ou pas du tout. Rester active consomme un peu plus de batterie.
L'application peut rester active
Android peut mettre l'application en veille
Autoriser à rester active
Sur les téléphones Samsung
Samsung met aussi les applications en veille selon ses propres règles. Dans les paramètres de la batterie, ouvrez les limites d'utilisation en arrière-plan et ajoutez Onion Messenger aux applications jamais mises en veille.
Ouvrir les paramètres de la batterie
Continuer
Sauvegarde
Exporter ou importer votre profil
Exporter le profil
Enregistre vos clés, nom, image, contacts, paramètres et adresses Tor et I2P dans un fichier chiffré. Toute personne qui a le fichier et le mot de passe peut le lire et se faire passer pour vous.
Importer un profil
Ouvre un fichier créé avec « Exporter le profil ». Il remplace le profil de cet appareil.
Choisir un fichier
Mot de passe
Au moins %1$s caractères. Il est impossible de le récupérer en cas d'oubli.
Répéter le mot de passe
Les mots de passe ne correspondent pas
Inclure les messages
Désactivez pour n'enregistrer que le profil et les contacts. Les fichiers ne sont jamais inclus.
Profil exporté
Mot de passe incorrect ou fichier endommagé
Ce n'est pas une sauvegarde Onion Messenger utilisable
Le fichier n'a pas pu être lu ou enregistré
Utilisez un profil sur un seul appareil à la fois. Si deux sont en ligne, les messages n'arrivent que sur l'un d'eux.
Remplacer ce profil ?
Le profil, les contacts et les messages actuels de cet appareil seront perdus si vous ne les avez pas exportés.
Remplacer
Annuler
Comme Tor, masque à qui vous parlez. La connexion peut prendre quelques minutes et consomme plus de batterie. Utile comme second chemin si Tor ne marche pas.
Afficher noms et messages dans les notifications
Si désactivé, les notifications indiquent seulement qu'un message est arrivé. Si activé, d'autres applis et l'historique des notifications pourraient les lire.
Nouveau message
Messages
Renommer
Vous seul voyez ce nom. Laissez vide pour reprendre « %1$s ».
Nom
Se fait appeler %1$s
Supprimer le contact
Supprimer %1$s ?
Le contact et tous les messages échangés seront supprimés de cet appareil. C'est irréversible. Le contact n'en est pas informé. Pour vous écrire de nouveau, il devra envoyer une nouvelle demande.
Il n'y a pas assez d'espace libre sur cet appareil pour les fichiers de %1$s.
Envoyer un fichier
Envoyer ce fichier ?
Le lieu, la date, l'appareil et les autres données cachées sont retirés de l'image avant l'envoi.
Le fichier est envoyé tel quel. Les documents et les vidéos peuvent contenir des données cachées, comme votre nom ou un lieu.
Préparation du fichier…
Les fichiers peuvent atteindre %1$s
Pas encore téléchargé
%1$s sur %2$s
N'est plus disponible
Télécharger
Ouvrir
Enregistrer une copie
Ici, le fichier est chiffré. Une copie enregistrée ne l'est pas, et l'application qui l'ouvre peut la conserver.
Supprimer le fichier
Ce fichier vient de %1$s. Ne l'ouvrez que si vous l'attendiez : un fichier peut être dangereux, même venant de personnes de confiance.
Aucune application de cet appareil ne peut ouvrir ce fichier
Téléchargements automatiques
Les fichiers plus gros attendent que vous touchiez « Télécharger ».
Jamais
Jusqu'à %1$s
Demandes de contact
Les personnes qui ont votre code peuvent demander à être ajoutées. Elles n'apprennent rien tant que vous n'acceptez pas.
Aucune demande
Autoriser les demandes de toute personne ayant mon code
Si désactivé, seules les personnes invitées peuvent faire une demande.
Nouvelle demande de contact
Accepter
Refuser
Tout refuser
Bloquer
Vous avez déjà un contact nommé %1$s. Cette demande vient avec d'autres clés : il peut s'agir de quelqu'un d'autre.
Votre demande est en route. Les messages pour %1$s attendent qu'elle soit acceptée.
Message joint à la demande (facultatif)
Sur invitation
Non vérifié
Vérifié
Les fichiers et images des contacts non vérifiés ne sont jamais téléchargés ni affichés sans votre accord.
Attention : d'autres clés sont apparues pour %1$s. Vérifiez de nouveau ce contact avant de lui faire confiance.
Invitations
Un code valable pour une seule demande, pendant 24 heures. C'est toujours vous qui décidez de l'accepter.
Nouvelle invitation
Valable jusqu'au %1$s
Révoquer
Cette invitation n'est plus valable
Bloqués
Débloquer
Vérifier le contact
Comparez ce numéro avec celui affiché sur le téléphone de %1$s, côte à côte ou lors d'un appel. S'ils sont identiques, personne ne s'est glissé entre vous.
Numéro de sécurité
Scanner plutôt son code
Marquer comme vérifié
Retirer la vérification
Nous sommes ensemble
J'ai scanné ce code sur son propre téléphone. Le contact est marqué comme vérifié.
Automatique (recommandé)
L’application demande au Tor Project quels ponts fonctionnent dans votre pays et essaie un autre type si l’un ne se connecte pas. La demande ressemble à la visite d’un site web ordinaire. Le Tor Project et le réseau qui la transporte voient votre adresse IP, jamais vos messages.
Trouver des ponts automatiquement
Tor ne parvient pas à se connecter
Tor est peut-être bloqué là où vous êtes. Un pont peut contourner le blocage.
Essai d’autres ponts. Cela peut prendre quelques minutes. Vous pouvez aussi choisir un pont vous-même.
Ce pont est peut-être bloqué là où vous êtes. Essayez les ponts automatiques ou un autre type.
Saisissez votre mot de passe
Déverrouiller
Mot de passe incorrect
Trop de tentatives. Réessayez dans %1$d s.
Verrouillage et confidentialité
Mot de passe activé
Aucun mot de passe
Mot de passe de l’application
Demandé à l’ouverture de l’application et après un moment en arrière-plan. Sans lui, votre profil, vos contacts, vos messages et vos fichiers ne peuvent pas être déchiffrés, même à partir d’une copie du stockage du téléphone. Si vous l’oubliez, tout est perdu : personne ne peut le récupérer.
Définir un mot de passe
Changer le mot de passe
Supprimer le mot de passe
Mot de passe actuel
Nouveau mot de passe
Le mot de passe doit être différent du code PIN d’urgence
Demander le mot de passe
Dès que l’application est fermée
Après %1$d min en arrière-plan
Verrouiller maintenant
Ferme l’application et oublie la clé. Tant que le mot de passe n’est pas saisi à nouveau, rien ne peut être lu et aucun message n’arrive.
Code PIN d’urgence
Saisir ce code PIN à la place du mot de passe efface aussitôt tout ce que contient l’application : profil, contacts, messages et fichiers. L’application semble alors nouvellement installée. C’est irréversible, et vos contacts n’en sont pas informés.
Définir un code PIN d’urgence
Changer le code PIN d’urgence
Supprimer le code PIN d’urgence
Code PIN d’urgence
Répéter le code PIN
Le code PIN doit être différent du mot de passe
Bloquer les captures d’écran
Masque aussi le contenu de l’application dans la liste des applications récentes.
Icône de l’application
L’apparence de l’application sur l’écran d’accueil. Tant qu’elle est déguisée, les notifications n’affichent ni noms ni texte. Les paramètres du téléphone montrent toujours son vrai nom.
Calculatrice
Notes
Météo
Ouvrir pour voir les nouveautés
Fonctionne en arrière-plan
L'application de %1$s a ouvert une nouvelle session sécurisée. Cela arrive quand l'application est réinstallée, transférée sur un autre téléphone ou restaurée depuis une sauvegarde. Si %1$s n'a rien fait de tout cela, quelqu'un d'autre a peut-être ses clés : demandez-le-lui par un autre moyen.
OK
Messages éphémères
Les nouveaux messages de cette discussion disparaissent des deux téléphones après le délai choisi : dès l'envoi pour ceux que vous envoyez, après lecture pour ceux que vous recevez. %1$s en est informé et peut aussi le modifier. Rien n'empêche quiconque de photographier un message avant.
Désactivé
%1$d minutes
1 heure
1 jour
1 semaine
Les messages disparaissent après %1$s
Masquer cette discussion
La discussion quitte la liste et ses notifications n'affichent ni nom ni texte. Pour la revoir, saisissez le même code dans Paramètres, Verrouillage et confidentialité, Discussions masquées. Un code oublié ne peut pas être récupéré.
Code
Répéter le code
Masquer
Afficher de nouveau cette discussion dans la liste
Discussions masquées
Saisissez un code pour afficher les discussions masquées avec celui-ci, jusqu'à ce que vous quittiez l'application pendant une minute. L'application n'indique jamais si un code est correct.
Afficher
Les discussions masquées sont affichées
Masquer de nouveau
Emoji
Clavier
Partager l'application
La donner à quelqu'un, même sans internet
Sans internet
Envoie le fichier d'installation de cette application, %1$s, par Quick Share, Bluetooth, une discussion ou tout autre moyen proposé par votre téléphone. Rien ne passe par nous, donc cela marche aussi là où le site est bloqué.
Envoyer le fichier d'installation
Pour la personne qui le reçoit
Ouvrez le fichier et autorisez l'installation quand Android le demande. Ne l'acceptez que de quelqu'un de confiance : un fichier modifié pourrait vous espionner. Si possible, comparez ces nombres avec ceux de la page de téléchargement du site ou du téléphone de l'expéditeur. Android refuse les mises à jour signées avec un autre certificat.
Certificat de signature, SHA-256
Fichier d'installation %1$s, SHA-256
Calcul en cours…
Avec internet
L'autre personne scanne ce code ou ouvre le lien, et télécharge l'application depuis le site.
Lien
Le lieu, l'appareil, les dates et d'autres détails cachés sont retirés de la vidéo avant l'envoi. L'image et le son ne changent pas.
Détails cachés non retirés
L'application n'a pas assez bien compris cette vidéo pour en retirer le lieu, l'appareil et les dates. Elle peut les contenir. Ne l'envoyez que si cela ne met personne en danger.
Envoyer telle quelle
Effacer après des mots de passe erronés
Après autant de mots de passe erronés d'affilée, tout est effacé dans l'application, comme avec le code d'urgence. L'écran de verrouillage ne le dit pas, et une faute de frappe compte aussi.
Après %1$d mots de passe erronés
Jamais
Transmettre vos ponts
Là où Tor est bloqué, les ponts qui marchent pour vous peuvent marcher pour un ami. Ne les donnez qu'à des personnes de confiance : qui les a peut les signaler pour qu'ils soient bloqués.
Ils apparaissent ici une fois Tor connecté par des ponts.
Code QR des ponts
Ponts utilisés : %1$d
Envoyer à un contact
Envoyés à %1$s
Utiliser ces ponts
Tor redémarrera avec ces ponts à la place de votre choix actuel. Ne les utilisez que si vous faites confiance à l'expéditeur : un pont voit que vous utilisez Tor, pas ce que vous faites.
Les utiliser
Scanner un code QR de ponts
Nouvelles versions
Activé
La version %1$s est disponible
Ceci est la version %1$s. L'application ne se met pas à jour seule : les nouvelles versions s'installent à la main, comme la première fois.
Chercher de nouvelles versions
Une fois par jour, l'application demande à GitHub par Tor quelles versions sont sorties. GitHub voit un utilisateur de Tor, pas vous. Rien n'est téléchargé.
Pas encore cherché : en attente de Tor.
Dernière recherche %1$s
Téléchargez-la sur le site ou GitHub, ou demandez-la à quelqu'un qui l'a. Avant l'installation, comparez le fichier et le certificat avec ces nombres. Elle s'installe par-dessus cette version et garde vos données.
Les notes de version indiquent un autre certificat de signature. N'installez pas cette version : elle ne vient peut-être pas de nous. Android la refuserait de toute façon comme mise à jour.
Page de téléchargement
Notes de version
Prendre une photo dans l’app
Prendre la photo
Changer de caméra
Photo à envoyer
Masquer les visages
Recherche des visages…
Aucun visage trouvé. Les visages de profil ou lointains peuvent échapper.
Visages masqués : %1$d. Les visages de profil ou lointains peuvent échapper.
Faites glisser sur autre chose pour le masquer ; touchez un cadre pour l’enlever. La photo est envoyée telle que vous la voyez, sans détails cachés, et n’est pas enregistrée dans la galerie.
Flou
Noir
Verrouillage rapide
Tout effacer dans l’app maintenant ? C’est irréversible.
Effacer
Connecter une app de panique ?
%1$s demande à pouvoir déclencher l’action de panique choisie dans les réglages de cette app. Les autres apps peuvent seulement la fermer et la verrouiller.
Connecter
Bouton de panique
Ajoutez la tuile « Verrouillage rapide » aux réglages rapides, ou connectez une app de panique comme Ripple. L’une ou l’autre fait alors ceci aussitôt, sans ouvrir l’app :
Fermer et verrouiller
Fermer, verrouiller et déguiser en calculatrice, si ce n’est déjà fait
Tout effacer (la tuile demande d’abord)
Sans mot de passe de l’app, fermer ne verrouille rien.
Aucune app de panique connectée. Une app de panique se connecte depuis ses propres réglages.
App de panique connectée : %1$s
Déconnecter
Si l’app n’est pas ouverte
Si vous n’ouvrez pas l’app pendant ce nombre de jours, elle peut envoyer un message que vous écrivez maintenant, et tout effacer. Une notification vous le rappelle la veille. Ouvrir le profil de couverture ne compte pas.
Jamais
Après %1$d jours
Puis tout effacer
Un jour après le message, ou aussitôt sans message. L’effacement fonctionne même app verrouillée ; le message ne part que si votre profil était ouvert, sans mot de passe ou déverrouillé.
Message à envoyer
Envoyé aux contacts choisis, dès que l’app est en ligne.
Message
Pas encore de contacts.
Retirer le message
Rappels
Il est temps de rouvrir l’app.
Profil de couverture
Un second profil séparé, avec son propre nom, sa propre adresse et ses contacts, pour le cas où l’on vous force à ouvrir l’app. Le mot de passe de couverture, tapé à la place du vôtre, l’ouvre, et ces réglages sur les mots de passe et l’effacement n’y apparaissent pas. Tant qu’il est ouvert, rien n’arrive pour votre propre profil. Quelqu’un qui connaît cette app peut deviner qu’un profil de couverture existe.
Créer un profil de couverture
En créer un nouveau
Supprimer le profil de couverture
Mot de passe de couverture
Doit différer de votre mot de passe et du code d’urgence
Avec un mot de passe, l’app déguisée s’ouvre comme une vraie calculatrice, des notes ou une météo. Pour retrouver vos discussions : dans la calculatrice, tapez le mot de passe comme un nombre puis = (maintenez = pour un mot de passe avec des lettres) ; dans les notes, recherchez-le ; dans la météo, maintenez le nom de la ville et saisissez-le comme ville. Le code d’urgence et le mot de passe de couverture y fonctionnent aussi. Un code erroné n’affiche rien.
Erreur
OK
Supprimer
Titre
Note
Rechercher dans les notes
Aucune note
Aucune note trouvée
Nouvelle note
Ensoleillé
Partiellement nuageux
Nuageux
Pluie
Averses
Choisir une ville
Hors ligne · mis à jour à %1$s
Ville
Valider
Définissez un mot de passe ci-dessus pour que l’app déguisée s’ouvre comme une vraie calculatrice, des notes ou une météo, et non directement sur vos discussions.
Message vocal
Choisissez comment sonne votre voix. Elle est modifiée sur ce téléphone, avant l’envoi ; seule la voix modifiée est envoyée.
Ma voix
Femme
Homme
Enfant
Grave
Robot
Vous rend difficile à reconnaître pour qui ne vous connaît pas. Pas face à un expert : une hauteur modifiée peut être en partie rétablie, et votre accent, votre façon de parler et vos mots restent. Robot change le plus.
Votre propre voix est envoyée. Quiconque la connaît, ou en a un enregistrement, peut vous reconnaître.
Enregistrer
Arrêter
Enregistrement %1$d:%2$02d
Modification de la voix…
Écouter
Recommencer
Le micro n’a pas pu être utilisé ou la voix n’a pas pu être modifiée.
Lire
Lecture impossible
Répondre
Vous
Ne pas répondre
Supprimer sur ce téléphone
Supprimer pour tous
Supprimer pour tous ?
Le message est supprimé ici et, dès que la personne est joignable, de son téléphone aussi, avec son fichier. Ce qu’elle a déjà lu, copié ou enregistré lui reste, et une application modifiée pourrait ignorer la demande.
Actions sur le message
Notes personnelles
Pour vous seul. Jamais envoyées, gardées chiffrées sur ce téléphone, et dans une sauvegarde seulement si elle contient les messages.
Écrire une note
Ajouter la note
Emoji
Économiser les données
Photos jusqu’à 1024 pixels, vidéos en 360p à 15 images par seconde, voix de moindre qualité. Sur les données mobiles, rien n’est téléchargé sans demander.
Vérifier la connexion
Ce qui peut bloquer
Regarde ce qui bloque le plus souvent les messages, avec seulement ce qu’Android et l’application savent déjà. Rien n’est envoyé pour vérifier.
Ce téléphone
Pas de réseau
Activez le Wi-Fi ou les données mobiles. Les contacts proches restent joignables par Bluetooth, s’il est activé.
Connecté à %1$s, mais sans internet
Android n’a pas pu joindre internet sur ce réseau. Une page de connexion, comme dans les hôtels et les cafés, ou un blocage peut être en cause. Ouvrez un navigateur pour voir, ou essayez un autre réseau.
Internet par %1$s
L’économiseur de données d’Android bloque l’application en arrière-plan
Les messages n’arrivent alors que lorsque l’application est ouverte. Dans les réglages d’Android, autorisez les données sans restriction pour Onion Messenger.
L’optimisation de la batterie peut retarder les messages
Android peut mettre l’application en veille, et les messages arrivent alors en retard.
Horloge réglée automatiquement : %1$s
Horloge réglée à la main : %1$s
Si la date ou l’heure est fausse de plus d’une heure environ, Tor ne peut pas se connecter. Vérifiez-les, ainsi que le fuseau horaire, ou passez-les en automatique.
Tor essaie depuis longtemps, il est peut-être bloqué ici. Essayez un pont.
Tor essaie depuis longtemps avec %1$s. Essayez un autre type de pont.
Aucune connexion n’est activée.
Contacts
Aucun contact n’a été injoignable récemment.
Contacts injoignables : %1$d
Leurs téléphones sont peut-être éteints ou hors ligne. Les messages attendent et partent dès qu’ils sont joignables.
Données
Utilisées par l’application depuis le démarrage du téléphone : %1$s
L’économie de données est activée : photos, vidéos et messages vocaux sont envoyés encore plus petits, et sur les données mobiles rien n’est téléchargé sans demander.
L’économie de données est désactivée. Elle s’active dans Données et téléchargements.
un VPN
le Wi-Fi
les données mobiles
Guide de sécurité
Conseils pour rester en sécurité
De courts conseils pour rester en sécurité. Ils font partie de l’application et se lisent sans internet.
Ce qu’elle protège, et ce qu’elle ne protège pas
Onion Messenger cache ce que vous écrivez, et à qui, aux réseaux intermédiaires, et n’a aucun serveur qui pourrait le livrer. Il ne vous protège pas d’un téléphone qui contient déjà un logiciel espion, de quelqu’un qui voit votre écran, ni de la personne à qui vous écrivez, qui peut tout copier ou photographier. C’est une bêta expérimentale que personne n’a auditée de façon indépendante.
S’assurer que c’est bien la bonne personne
N’importe qui peut prendre n’importe quel nom. Comparez vos codes en personne, ou lors d’un appel où vous reconnaissez la voix, et marquez le contact comme vérifié. Si l’application signale que les clés d’un contact vérifié ont changé, demandez-lui par un autre moyen avant d’écrire quoi que ce soit de sensible.
Verrouiller l’application
Définissez un mot de passe et faites-le demander dès que l’application est fermée. Un code PIN d’urgence saisi à la place du mot de passe efface tout. L’icône peut ressembler à une calculatrice, des notes ou la météo ; l’application fonctionne alors comme telle et n’ouvre vos discussions qu’avec votre code.
Si votre téléphone risque d’être pris
Utilisez les messages éphémères pour les discussions importantes, et supprimez ce dont vous n’avez plus besoin. Ajoutez la tuile Verrouillage rapide aux réglages rapides pour fermer l’application d’un geste. Si l’on peut vous forcer à ouvrir l’application, un profil de couverture avec des contacts anodins s’ouvre avec un second mot de passe. Si vous risquez de ne pas récupérer votre téléphone, choisissez l’effacement après des jours sans ouverture.
Photos, vidéos et voix
Le lieu, l’appareil et les dates sont retirés des photos et de la plupart des vidéos avant l’envoi, mais ce qu’elles montrent peut encore vous trahir : visages, panneaux, fenêtres, uniformes. Masquez ce qui n’est pas nécessaire. Une voix modifiée vous rend difficile à reconnaître pour des inconnus, mais pas pour un expert, et vos mots et votre façon de parler restent.
Ne pas être localisé
Tor et I2P ne révèlent pas où vous êtes. Les connexions directes montrent votre adresse internet au contact et restent désactivées tant que vous ne les autorisez pas pour une personne : ne les autorisez jamais pour quelqu’un en qui vous n’avez pas une confiance totale. Le Wi-Fi et le Bluetooth montrent aux personnes proches que quelqu’un utilise l’application ; ne les activez qu’en cas de besoin.
Quand internet est censuré
Si Tor ne se connecte pas, choisissez les ponts automatiques ou Snowflake dans les réglages des ponts, et ouvrez la vérification de la connexion. Sans internet, les contacts proches peuvent encore écrire par Wi-Fi ou Bluetooth, et l’application ainsi que des ponts qui fonctionnent peuvent passer d’un téléphone à l’autre.
Obtenir l’application en sécurité
Installez-la uniquement depuis le site officiel, depuis GitHub ou par quelqu’un de confiance, et comparez l’empreinte du certificat affichée dans Partager l’application. Une copie venue d’ailleurs peut avoir été modifiée. Protégez les sauvegardes par un mot de passe solide, et ne les gardez pas sur le téléphone lui-même.
Votre téléphone
Gardez Android à jour, utilisez un verrouillage d’écran et n’installez pas d’applications inutiles. Les applications qui peuvent lire l’écran, comme des claviers de fabricants inconnus ou des outils d’accessibilité, peuvent aussi lire vos messages.
Données et téléchargements
Envoi des photos, vidéos et de la voix
Normal
Photos jusqu’à 1600 pixels, vidéos en 480p, voix claire. Largement assez pour un écran de téléphone.
Original
Photos et vidéos telles quelles, seulement sans les informations cachées. Utilise le plus de données.
Elle est envoyée plus petite, à la taille choisie ci-dessus.
Elle est d’abord réduite, ce qui peut prendre une minute. Gardez la discussion ouverte pendant ce temps.
Envoyer l’original
La vidéo n’a pas pu être réduite
Ce téléphone n’a pas pu la réencoder. Elle peut être envoyée telle quelle, toujours sans informations cachées, mais elle utilise plus de données.
Photo
Vidéo
Son activé
Son coupé
Lancer l’enregistrement
Arrêter l’enregistrement
Envoyer cette vidéo ?
Enregistrée dans l’application et jamais dans la galerie. Le lieu, l’appareil et les dates sont retirés avant l’envoi.
Masquer les visages dans la vidéo
Recherche des visages… %1$d %%
Visages trouvés à %1$d moments sur %2$d. Les visages de profil, détournés ou lointains peuvent échapper : marquez-les à la main.
Aucun visage trouvé. Les visages de profil, détournés ou lointains peuvent échapper : marquez-les à la main.
Faites glisser pour vérifier chaque moment tel qu’il sera envoyé. Tracez une zone pour la masquer dans toute la vidéo ; touchez un cadre pour la démasquer.
Flouter tout sauf une zone
Tracez la zone à garder nette. Tout le reste est flouté, et les visages qui s’y trouvent restent masqués.
Le plus petit
Images jusqu’à 800 pixels, vidéos en 240p à 12 images par seconde, voix en qualité minimale, pour les connexions lentes, bloquées ou coûteuses. Sur les données mobiles, rien n’est téléchargé sans demander.
Environ %1$s
Appeler
Les appels ont besoin du micro. Vous pouvez l’autoriser dans les réglages Android de l’app.
Appel en cours…
Ça sonne…
Appel entrant
Répondre
Refuser
Raccrocher
Muet
Haut-parleur
Par %1$s
le Wi-Fi local
Internet
Appel terminé
Refusé
Occupé
Pas de réponse
Injoignable pour le moment
Connexion perdue
Appel manqué
Appels
Appel en cours
Appel en cours
L’app indique qui appelle.
Voix : %1$s
Appel sortant
Annulé
Ce que voit l'autre personne
Recherche des visages…
Sans la caméra, l'autre personne vous entend seulement.
Activer la caméra
Couper la caméra
Changer de caméra
Visages : %1$s
Flouter tout sauf le centre
Les visages détournés ou lointains peuvent être manqués. Votre image dans le coin est exactement ce qui est envoyé.
Non masqués
Ajouter un fichier ou une photo
Caméra
Changer'''
T['es']='''Atrás
No se pueden abrir tus datos
No se ha podido leer el almacenamiento cifrado de este dispositivo. No se ha borrado ni sobrescrito nada.
Te damos la bienvenida a Onion Messenger
Los mensajes viajan directamente entre dispositivos. No hay cuenta ni servidor. Elige el nombre que verán tus contactos.
Esta es una beta experimental que no ha sido auditada de forma independiente. No confíes en ella si tu seguridad depende del secreto.
Tu nombre
Crear perfil
Wi-Fi
Bluetooth
IP directa
Desactivado
Conectando: %1$d %%
Sin red
Activado
Activa el Bluetooth y permite el acceso
No compatible con este dispositivo
Error: %1$s
Estás sin conexión
Conectar
Desconectar
Todas las conexiones están desactivadas en los ajustes
Ajustes
Aún no hay contactos
Comparte tu código o añade el de otra persona. Podréis escribiros cuando se acepte la solicitud.
Mi código
Añadir contacto
Aún no hay mensajes
Tú: %1$s
Deja que tu contacto lo escanee o envíaselo por un medio en el que ambos confiéis.
Aún no tienes dirección. Hasta que Tor o I2P se conecte por primera vez, este código solo funciona de cerca, por Wi-Fi o Bluetooth.
Código QR con tu código de contacto
Tu dirección
Huella de las claves
Copiar
Compartir
Código de contacto de Onion Messenger
Incluir mi dirección IP
Cualquiera que vea este código conocerá tu dirección IP.
Escanear código QR
Apunta la cámara al código de tu contacto
Código de contacto
Este código de contacto no es válido
Este es tu propio código
Este contacto solo usa conexiones que esta versión no admite
Si este código no viene directamente de la pantalla de tu contacto, comparad la huella.
Mensaje
Enviar
En espera
Entregado
Saluda a %1$s
No se puede contactar con %1$s ahora mismo. Los mensajes en espera se envían automáticamente.
%1$s no ha aceptado tus mensajes. ¿Ha añadido tu código?
Las claves encontradas en esta dirección no pertenecen a %1$s. No se ha enviado nada. Pídele un código nuevo.
Este mensaje es demasiado largo
Detalles del contacto
Direcciones
Ninguna conocida
Permitir conexión directa
Más rápida que Tor, pero %1$s y tú veréis la dirección IP del otro. Ambos tenéis que permitirlo.
Conexiones
Oculta dónde estás y con quién hablas. Recomendado.
Encuentra contactos en la misma red, incluso sin internet. Otras personas de la red pueden ver que usas esta aplicación.
Encuentra contactos a pocos metros, incluso sin internet. Las personas cercanas pueden ver que alguien usa esta aplicación.
Conecta por internet sin Tor, solo con los contactos que permitas. Ellos y los operadores de red pueden ver tu dirección IP.
Puerto
Dirección pública (opcional)
Rellénalo si tu router redirige el puerto %1$s a este dispositivo.
Guardar
Puente de Tor
Usa un puente si Tor está bloqueado donde estás.
Sin puente
obfs4 integrado
Snowflake integrado
Mis propios puentes
Puentes, uno por línea
Consíguelos en bridges.torproject.org o con @GetBridgesBot en Telegram.
Este puente no es válido
Idioma
Predeterminado del sistema
Onion Messenger está activo
Tus contactos pueden localizarte
Conexión
Se muestra mientras tus contactos pueden localizarte
Chats
Perfil
Imagen, claves y copia de seguridad
Elegir imagen
Quitar
Tus contactos ven esta imagen. Se les envía cifrada.
Tus contactos ven este nombre. Se les envía cifrado.
Funcionamiento en segundo plano
Los mensajes llegan directamente desde el otro teléfono, así que esta aplicación tiene que seguir localizable. Android puede suspenderla para ahorrar batería, y entonces los mensajes llegan tarde o no llegan. Mantenerse activa gasta un poco más de batería.
La aplicación puede mantenerse activa
Android puede suspender la aplicación
Permitir que siga activa
En teléfonos Samsung
Samsung también suspende aplicaciones según sus propias reglas. En los ajustes de batería, abre los límites de uso en segundo plano y añade Onion Messenger a las aplicaciones que nunca se suspenden.
Abrir ajustes de batería
Continuar
Copia de seguridad
Exportar o importar tu perfil
Exportar perfil
Guarda tus claves, nombre, imagen, contactos, ajustes y direcciones de Tor e I2P en un archivo cifrado. Quien tenga el archivo y la contraseña podrá leerlo y hacerse pasar por ti.
Importar perfil
Abre un archivo creado con «Exportar perfil». Sustituye el perfil de este dispositivo.
Elegir archivo
Contraseña
Al menos %1$s caracteres. No se puede recuperar si la olvidas.
Repetir contraseña
Las contraseñas no coinciden
Incluir mensajes
Desactívalo para guardar solo el perfil y los contactos. Los archivos nunca se incluyen.
Perfil exportado
Contraseña incorrecta o archivo dañado
Esto no es una copia de Onion Messenger utilizable
No se ha podido leer o guardar el archivo
Usa un perfil en un solo dispositivo a la vez. Si hay dos conectados, los mensajes solo llegan a uno.
¿Sustituir este perfil?
El perfil, los contactos y los mensajes actuales de este dispositivo se perderán si no los has exportado.
Sustituir
Cancelar
Como Tor, oculta con quién hablas. Conectarse puede tardar unos minutos y gasta más batería. Útil como segunda vía si Tor falla.
Mostrar nombres y mensajes en las notificaciones
Si está desactivado, las notificaciones solo dicen que ha llegado un mensaje. Si está activado, otras apps y el historial de notificaciones podrían leerlos.
Mensaje nuevo
Mensajes
Cambiar nombre
Solo tú ves este nombre. Déjalo vacío para volver a usar «%1$s».
Nombre
Se hace llamar %1$s
Eliminar contacto
¿Eliminar a %1$s?
El contacto y todos los mensajes con esta persona se borrarán de este dispositivo. No se puede deshacer. No recibirá ningún aviso. Para volver a escribirte tendrá que enviar una nueva solicitud.
No hay suficiente espacio libre en este dispositivo para los archivos de %1$s.
Enviar un archivo
¿Enviar este archivo?
El lugar, la fecha, el dispositivo y otros datos ocultos se quitan de la imagen antes de enviarla.
El archivo se envía tal como está. Los documentos y vídeos pueden contener datos ocultos, como tu nombre o un lugar.
Preparando el archivo…
Los archivos pueden ocupar hasta %1$s
Aún no descargado
%1$s de %2$s
Ya no está disponible
Descargar
Abrir
Guardar una copia
Aquí el archivo está cifrado. Una copia guardada no lo está, y la aplicación con la que lo abras puede conservarlo.
Eliminar archivo
Este archivo viene de %1$s. Ábrelo solo si lo esperabas: un archivo puede ser dañino aunque venga de personas de confianza.
Ninguna aplicación de este dispositivo puede abrir este archivo
Descargas automáticas
Los archivos más grandes esperan a que toques «Descargar».
Nunca
Hasta %1$s
Solicitudes de contacto
Quien tenga tu código puede pedirte que le añadas. No sabrá nada hasta que aceptes.
No hay solicitudes
Permitir solicitudes de cualquiera con mi código
Si está desactivado, solo pueden pedirlo quienes tengan una invitación.
Nueva solicitud de contacto
Aceptar
Rechazar
Rechazar todas
Bloquear
Ya tienes un contacto llamado %1$s. Esta solicitud llega con otras claves, así que puede ser de otra persona.
Tu solicitud está en camino. Los mensajes para %1$s esperan hasta que se acepte.
Mensaje con la solicitud (opcional)
Con invitación
Sin verificar
Verificado
Los archivos e imágenes de contactos sin verificar nunca se descargan ni se muestran sin que lo pidas.
Cuidado: han aparecido otras claves para %1$s. Vuelve a verificar este contacto antes de confiar en él.
Invitaciones
Un código que sirve para una sola solicitud, durante 24 horas. Tú sigues decidiendo si la aceptas.
Nueva invitación
Válida hasta %1$s
Revocar
Esta invitación ya no es válida
Bloqueados
Desbloquear
Verificar contacto
Compara este número con el del teléfono de %1$s, en persona o en una llamada. Si son iguales, nadie se ha interpuesto entre vosotros.
Número de seguridad
Escanear su código
Marcar como verificado
Quitar la verificación
Estamos juntos
He escaneado este código desde su propio teléfono. El contacto se marca como verificado.
Automático (recomendado)
La app pregunta al Tor Project qué puentes funcionan en tu país y prueba otro tipo si uno no conecta. La solicitud parece la visita a un sitio web corriente. El Tor Project y la red que la transporta ven tu dirección IP, nunca tus mensajes.
Buscar puentes automáticamente
Tor no consigue conectarse
Puede que Tor esté bloqueado donde estás. Un puente puede saltarse el bloqueo.
Probando otros puentes. Puede tardar unos minutos. También puedes elegir un puente tú mismo.
Puede que este puente esté bloqueado donde estás. Prueba los puentes automáticos u otro tipo.
Introduce tu contraseña
Desbloquear
Contraseña incorrecta
Demasiados intentos. Vuelve a intentarlo en %1$d s.
Bloqueo y privacidad
Contraseña activada
Sin contraseña
Contraseña de la app
Se pide al abrir la app y tras un rato en segundo plano. Sin ella, tu perfil, tus contactos, tus mensajes y tus archivos no se pueden descifrar, ni siquiera desde una copia del almacenamiento del teléfono. Si la olvidas, se pierde todo: nadie puede recuperarla.
Poner una contraseña
Cambiar contraseña
Quitar contraseña
Contraseña actual
Contraseña nueva
La contraseña debe ser distinta del PIN de emergencia
Pedir la contraseña
En cuanto se cierra la app
Tras %1$d min en segundo plano
Bloquear ahora
Cierra la app y olvida la clave. Hasta que se vuelva a introducir la contraseña, no se puede leer nada ni llegan mensajes.
PIN de emergencia
Introducir este PIN en lugar de la contraseña borra al instante todo lo que hay en la app: perfil, contactos, mensajes y archivos. Después la app parece recién instalada. No se puede deshacer, y tus contactos no reciben ningún aviso.
Poner un PIN de emergencia
Cambiar el PIN de emergencia
Quitar el PIN de emergencia
PIN de emergencia
Repetir PIN
El PIN debe ser distinto de la contraseña
Bloquear capturas de pantalla
También oculta el contenido de la app en la lista de apps recientes.
Icono de la app
Cómo aparece la app en la pantalla de inicio. Mientras está disfrazada, las notificaciones no muestran nombres ni texto. Los ajustes del teléfono siguen mostrando su nombre real.
Calculadora
Notas
El tiempo
Abre para ver las novedades
Funcionando en segundo plano
La aplicación de %1$s inició una nueva sesión segura. Eso ocurre cuando la aplicación se reinstala, se pasa a otro teléfono o se restaura desde una copia de seguridad. Si %1$s no hizo nada de esto, puede que otra persona tenga sus claves: pregúntele por otra vía.
Aceptar
Mensajes temporales
Los mensajes nuevos de este chat desaparecen de los dos teléfonos tras el tiempo elegido: los que envía, desde el envío; los que recibe, desde que los ve. %1$s recibe el aviso y también puede cambiarlo. Nada impide que alguien fotografíe antes un mensaje.
Desactivado
%1$d minutos
1 hora
1 día
1 semana
Los mensajes desaparecen tras %1$s
Ocultar este chat
El chat sale de la lista y sus notificaciones no muestran ni nombre ni texto. Para volver a verlo, introduzca el mismo código en Ajustes, Bloqueo y privacidad, Chats ocultos. Un código olvidado no se puede recuperar.
Código
Repetir código
Ocultar
Volver a mostrar este chat en la lista
Chats ocultos
Introduzca un código para mostrar los chats ocultos con él, hasta que salga de la aplicación durante un minuto. La aplicación nunca dice si un código es correcto.
Mostrar
Se muestran los chats ocultos
Volver a ocultar
Emoji
Teclado
Compartir la aplicación
Dársela a alguien, incluso sin internet
Sin internet
Envía el archivo de instalación de esta aplicación, %1$s, por Quick Share, Bluetooth, un chat o lo que ofrezca su teléfono. Nada pasa por nosotros, así que también funciona donde el sitio web está bloqueado.
Enviar el archivo de instalación
Para quien lo recibe
Abra el archivo y permita la instalación cuando Android lo pida. Acéptelo solo de alguien de confianza: un archivo modificado podría espiarle. Si puede, compare estos números con los de la página de descarga del sitio o con el teléfono de quien lo envía. Android rechaza actualizaciones firmadas con otro certificado.
Certificado de firma, SHA-256
Archivo de instalación %1$s, SHA-256
Calculando…
Con internet
La otra persona escanea este código o abre el enlace, y descarga la aplicación del sitio web.
Enlace
El lugar, el dispositivo, las fechas y otros detalles ocultos se quitan del vídeo antes de enviarlo. La imagen y el sonido no cambian.
Detalles ocultos no quitados
La aplicación no pudo entender este vídeo lo bastante para quitar el lugar, el dispositivo y las fechas. Puede contenerlos. Envíelo solo si eso no pone a nadie en peligro.
Enviar tal cual
Borrar tras contraseñas erróneas
Tras tantas contraseñas erróneas seguidas, se borra todo en la aplicación, como con el PIN de emergencia. La pantalla de bloqueo no lo dice, y un error al teclear también cuenta.
Tras %1$d contraseñas erróneas
Nunca
Pasar sus puentes
Donde Tor está bloqueado, los puentes que le funcionan pueden funcionarle a un amigo. Déselos solo a personas de confianza: quien los tenga puede denunciarlos para que los bloqueen.
Aparecen aquí cuando Tor se ha conectado mediante puentes.
Código QR de los puentes
Puentes en uso: %1$d
Enviar a un contacto
Enviados a %1$s
Usar estos puentes
Tor se reiniciará con estos puentes en lugar de su elección actual. Úselos solo si confía en quien los envió: un puente ve que usa Tor, pero no lo que hace.
Usarlos
Escanear un código QR de puentes
Nuevas versiones
Activado
La versión %1$s está disponible
Esta es la versión %1$s. La aplicación no se actualiza sola: las versiones nuevas se instalan a mano, como la primera vez.
Buscar versiones nuevas
Una vez al día, la aplicación pregunta a GitHub por Tor qué versiones han salido. GitHub ve a un usuario de Tor, no a usted. No se descarga nada.
Aún no se ha buscado: esperando a Tor.
Última búsqueda %1$s
Descárguela del sitio web o de GitHub, o pídasela a alguien que la tenga. Antes de instalarla, compare el archivo y el certificado con estos números. Se instala sobre esta versión y conserva sus datos.
Las notas de la versión indican otro certificado de firma. No instale esta versión: puede que no venga de nosotros. Android la rechazaría de todos modos como actualización.
Página de descarga
Notas de la versión
Hacer una foto en la app
Hacer la foto
Cambiar de cámara
Foto que se enviará
Tapar caras
Buscando caras…
No se han encontrado caras. Las caras de perfil o lejanas pueden pasarse por alto.
Caras tapadas: %1$d. Las caras de perfil o lejanas pueden pasarse por alto.
Arrastra sobre cualquier otra cosa para taparla; toca un marco para quitarlo. La foto se envía tal como la ves, sin detalles ocultos, y no se guarda en la galería.
Desenfoque
Negro
Bloqueo rápido
¿Borrar ahora todo lo de la app? No se puede deshacer.
Borrar
¿Conectar una app de pánico?
%1$s pide poder iniciar la acción de pánico elegida en los ajustes de esta app. Las demás apps solo pueden cerrarla y bloquearla.
Conectar
Botón de pánico
Añade el mosaico «Bloqueo rápido» a los ajustes rápidos, o conecta una app de pánico como Ripple. Cualquiera de los dos hace esto al instante, sin abrir la app:
Cerrar y bloquear
Cerrar, bloquear y disfrazar de calculadora, si aún no está disfrazada
Borrar todo (el mosaico pregunta antes)
Sin contraseña de la app, cerrar no bloquea nada.
No hay ninguna app de pánico conectada. Una app de pánico se conecta desde sus propios ajustes.
App de pánico conectada: %1$s
Desconectar
Si no se abre la app
Si no abres la app durante estos días, puede enviar un mensaje que escribes ahora, y borrarlo todo. Una notificación te lo recuerda el día antes. Abrir el perfil de tapadera no cuenta.
Nunca
Tras %1$d días
Después, borrarlo todo
Un día después del mensaje, o al instante si no hay. Borrar funciona también con la app bloqueada; el mensaje solo sale si tu perfil estaba abierto, sin contraseña o desbloqueado.
Mensaje que enviar
Se envía a los contactos que elijas, en cuanto la app esté en línea.
Mensaje
Aún no hay contactos.
Quitar el mensaje
Recordatorios
Es hora de volver a abrir la app.
Perfil de tapadera
Un segundo perfil aparte, con su propio nombre, dirección y contactos, para cuando te obliguen a abrir la app. La contraseña de tapadera, escrita en lugar de la tuya, lo abre, y allí no aparecen estos ajustes de contraseñas y borrado. Mientras está abierto, no llega nada para tu propio perfil. Quien conozca esta app puede sospechar que existe un perfil de tapadera.
Crear un perfil de tapadera
Empezar uno nuevo
Eliminar el perfil de tapadera
Contraseña de tapadera
Debe ser distinta de tu contraseña y del PIN de emergencia
Con una contraseña, la app disfrazada se abre como una calculadora, notas o tiempo que funcionan. Para llegar a tus chats: en la calculadora, escribe la contraseña como número y pulsa = (mantén = si tiene letras); en las notas, búscala; en el tiempo, mantén pulsado el nombre de la ciudad y escríbela como ciudad. El PIN de emergencia y la contraseña de tapadera también funcionan allí. Un código incorrecto no muestra nada.
Error
Listo
Eliminar
Título
Nota
Buscar notas
No hay notas
No se han encontrado notas
Nueva nota
Soleado
Parcialmente nublado
Nublado
Lluvia
Chubascos
Elegir una ciudad
Sin conexión · actualizado a las %1$s
Ciudad
Aceptar
Pon una contraseña arriba para que la app disfrazada se abra como una calculadora, notas o tiempo que funcionan, en vez de directamente en tus chats.
Mensaje de voz
Elige cómo suena tu voz. Se cambia en este teléfono, antes de enviarla; solo se envía la voz cambiada.
Voz propia
Mujer
Hombre
Niño
Grave
Robot
Hace difícil que te reconozca quien no te conoce. No frente a un experto: un tono cambiado puede deshacerse en parte, y tu acento, tu forma de hablar y tus palabras se mantienen. Robot es lo que más cambia.
Se envía tu propia voz. Quien la conozca, o tenga una grabación, puede reconocerte.
Grabar
Detener
Grabando %1$d:%2$02d
Cambiando la voz…
Escuchar
Grabar de nuevo
No se pudo usar el micrófono o cambiar la voz.
Reproducir
No se puede reproducir
Responder
Tú
No responder
Eliminar en este teléfono
Eliminar para todos
¿Eliminar para todos?
El mensaje se elimina aquí y, en cuanto se pueda contactar a la otra persona, también de su teléfono, con su archivo. Lo que ya haya leído, copiado o guardado se queda con ella, y una aplicación modificada podría ignorar la petición.
Acciones del mensaje
Notas personales
Solo para ti. Nunca se envían, se guardan cifradas en este teléfono y en una copia de seguridad solo si incluye los mensajes.
Escribe una nota
Añadir nota
Emoji
Ahorrar datos
Fotos de hasta 1024 píxeles, vídeos en 360p a 15 imágenes por segundo, voz de menor calidad. Con datos móviles, nada se descarga sin preguntar.
Comprobar la conexión
Qué puede estar impidiéndolo
Revisa lo que suele detener los mensajes, usando solo lo que Android y la aplicación ya saben. No se envía nada para comprobarlo.
Este teléfono
Sin red
Activa el Wi-Fi o los datos móviles. Los contactos cercanos siguen al alcance por Bluetooth, si está activado.
Conectado a %1$s, pero sin internet
Android no pudo llegar a internet en esta red. Puede haber una página de inicio de sesión, como en hoteles y cafeterías, o un bloqueo. Abre un navegador para verlo o prueba otra red.
Internet por %1$s
El ahorro de datos de Android bloquea la aplicación en segundo plano
Los mensajes solo llegan entonces mientras la aplicación está abierta. En los ajustes de Android, permite datos sin restricciones para Onion Messenger.
La optimización de batería puede retrasar los mensajes
Android puede dormir la aplicación, y los mensajes llegan tarde.
Reloj automático: %1$s
Reloj ajustado a mano: %1$s
Si la fecha o la hora tienen un error de más de una hora aproximadamente, Tor no puede conectarse. Revísalas, y la zona horaria, o ponlas en automático.
Tor lleva mucho tiempo intentándolo, quizá esté bloqueado aquí. Prueba un puente.
Tor lleva mucho tiempo intentándolo con %1$s. Prueba otro tipo de puente.
No hay ninguna conexión activada.
Contactos
Ningún contacto ha estado fuera de alcance últimamente.
Contactos fuera de alcance: %1$d
Puede que sus teléfonos estén apagados o sin conexión. Los mensajes esperan y salen en cuanto se pueda llegar a ellos.
Datos
Usados por la aplicación desde que se encendió el teléfono: %1$s
El ahorro de datos está activado: las fotos, los vídeos y los mensajes de voz se envían aún más pequeños, y con datos móviles nada se descarga sin preguntar.
El ahorro de datos está desactivado. Se activa en Datos y descargas.
una VPN
Wi-Fi
datos móviles
Guía de seguridad
Consejos para estar a salvo
Consejos breves para estar a salvo. Forman parte de la aplicación, así que se pueden leer sin internet.
Lo que protege y lo que no
Onion Messenger oculta lo que escribes, y a quién, de las redes intermedias, y no tiene ningún servidor que pudiera entregarlo. No te protege de un teléfono que ya tenga software espía, de alguien que vea tu pantalla ni de la persona a la que escribes, que puede copiar o fotografiar cualquier cosa. Es una beta experimental que nadie ha auditado de forma independiente.
Asegúrate de que es quien dice ser
Cualquiera puede usar cualquier nombre. Comparad vuestros códigos en persona, o en una llamada en la que reconozcas la voz, y marca el contacto como verificado. Si la aplicación avisa de que las claves de un contacto verificado han cambiado, pregúntale por otra vía antes de escribir nada delicado.
Bloquea la aplicación
Pon una contraseña y haz que se pida en cuanto se cierre la aplicación. Un PIN de emergencia escrito en lugar de la contraseña lo borra todo. El icono puede parecer una calculadora, notas o el tiempo; la aplicación funciona así y solo abre tus chats con tu código.
Si te pueden quitar el teléfono
Usa mensajes temporales en los chats importantes y borra lo que ya no necesites. Añade el botón Bloqueo rápido a los ajustes rápidos para cerrar la aplicación con un toque. Si te pueden obligar a abrir la aplicación, un perfil de tapadera con contactos inofensivos se abre con una segunda contraseña. Si puede que no recuperes el teléfono, elige borrar todo tras días sin abrir la aplicación.
Fotos, vídeos y voz
El lugar, el dispositivo y las fechas se quitan de las fotos y de la mayoría de los vídeos antes de enviarlos, pero lo que muestran aún puede delatarte: caras, letreros, ventanas, uniformes. Tapa lo que no haga falta. Una voz cambiada hace que los desconocidos te reconozcan difícilmente, pero no un experto, y tus palabras y tu forma de hablar se mantienen.
Que no te localicen
Tor e I2P no revelan dónde estás. Las conexiones directas muestran tu dirección de internet al contacto y están desactivadas hasta que las permites para una persona: nunca las permitas con alguien en quien no confíes del todo. El Wi-Fi y el Bluetooth muestran a quien esté cerca que alguien usa la aplicación; actívalos solo cuando los necesites.
Cuando internet está censurado
Si Tor no conecta, elige puentes automáticos o Snowflake en los ajustes de puentes y abre la comprobación de la conexión. Sin internet, los contactos cercanos pueden seguir escribiendo por Wi-Fi o Bluetooth, y la aplicación y los puentes que funcionan pueden pasarse de teléfono a teléfono.
Consigue la aplicación de forma segura
Instálala solo desde la web oficial, desde GitHub o a través de alguien de confianza, y compara la huella del certificado que aparece en Compartir la aplicación. Una copia de otro sitio puede haber sido modificada. Protege las copias de seguridad con una contraseña fuerte y no las guardes en el propio teléfono.
Tu teléfono
Mantén Android actualizado, usa un bloqueo de pantalla y no instales aplicaciones que no necesites. Las aplicaciones que pueden leer la pantalla, como teclados de fabricantes desconocidos o herramientas de accesibilidad, también pueden leer tus mensajes.
Datos y descargas
Envío de fotos, vídeos y voz
Normal
Fotos de hasta 1600 píxeles, vídeos en 480p, voz clara. De sobra para la pantalla de un teléfono.
Original
Fotos y vídeos tal como son, solo sin los datos ocultos. Usa más datos.
Se envía más pequeña, al tamaño elegido arriba.
Primero se hace más pequeño, lo que puede tardar un minuto. Mantén el chat abierto mientras tanto.
Enviar original
No se pudo hacer más pequeño el vídeo
Este teléfono no pudo codificarlo de nuevo. Se puede enviar tal como es, igualmente sin datos ocultos, pero usa más datos.
Foto
Vídeo
Con sonido
Sin sonido
Empezar a grabar
Dejar de grabar
¿Enviar este vídeo?
Grabado en la aplicación y nunca guardado en la galería. El lugar, el dispositivo y las fechas se quitan antes de enviarlo.
Tapar caras en el vídeo
Buscando caras… %1$d %%
Caras encontradas en %1$d de %2$d momentos. Las caras de perfil, de espaldas o lejanas pueden escaparse: márcalas a mano.
No se han encontrado caras. Las caras de perfil, de espaldas o lejanas pueden escaparse: márcalas a mano.
Desliza para revisar cualquier momento tal como se enviará. Arrastra para tapar una zona en todo el vídeo; toca un marco para destaparla.
Desenfocar todo menos una zona
Arrastra sobre la zona que quieres mantener nítida. Todo lo demás se desenfoca, y las caras dentro siguen tapadas.
Lo más pequeño
Imágenes de hasta 800 píxeles, vídeos a 240p y 12 fotogramas por segundo, voz en la calidad más baja, para conexiones lentas, bloqueadas o caras. Con datos móviles, nada se descarga sin preguntar.
Unos %1$s
Llamar
Las llamadas necesitan el micrófono. Puedes permitirlo en los ajustes de Android de la app.
Llamando…
Sonando…
Llamada entrante
Responder
Rechazar
Colgar
Silenciar
Altavoz
Por %1$s
la wifi local
internet
Llamada finalizada
Rechazada
Ocupado
Sin respuesta
No disponible ahora
Conexión perdida
Llamada perdida
Llamadas
Llamada en curso
Llamada en curso
Quién llama se ve en la app.
Voz: %1$s
Llamada saliente
Cancelada
Lo que ve la otra persona
Buscando caras…
Sin la cámara, la otra persona solo te oye.
Activar cámara
Desactivar cámara
Cambiar de cámara
Caras: %1$s
Difuminar todo menos el centro
Las caras de perfil o lejanas pueden pasarse por alto. Tu imagen en la esquina es exactamente lo que se envía.
Sin tapar
Añadir un archivo o una foto
Cámara
Cambiar'''
T['pt']='''Voltar
Não é possível abrir os seus dados
Não foi possível ler o armazenamento cifrado deste dispositivo. Nada foi apagado nem substituído.
Boas-vindas ao Onion Messenger
As mensagens viajam diretamente entre dispositivos. Não há conta nem servidor. Escolha o nome que os seus contactos verão.
Esta é uma versão beta experimental que não foi auditada de forma independente. Não confie nela se a sua segurança depender do sigilo.
O seu nome
Criar perfil
Wi-Fi
Bluetooth
IP direto
Desligado
A ligar: %1$d%%
Sem rede
Ligado
Ligue o Bluetooth e permita o acesso
Não suportado neste dispositivo
Erro: %1$s
Está offline
Ligar
Desligar
Todas as ligações estão desativadas nas definições
Definições
Ainda não há contactos
Partilhe o seu código ou adicione o de outra pessoa. Poderão escrever-se quando o pedido for aceite.
O meu código
Adicionar contacto
Ainda não há mensagens
Você: %1$s
Deixe o seu contacto ler este código ou envie-o por um meio em que ambos confiem.
Ainda não tem endereço. Até o Tor ou o I2P se ligar pela primeira vez, este código só funciona por perto, por Wi-Fi ou Bluetooth.
Código QR com o seu código de contacto
O seu endereço
Impressão digital das chaves
Copiar
Partilhar
Código de contacto do Onion Messenger
Incluir o meu endereço IP
Quem vir este código ficará a saber o seu endereço IP.
Ler código QR
Aponte a câmara para o código do seu contacto
Código de contacto
Este código de contacto não é válido
Este é o seu próprio código
Este contacto só usa ligações que esta versão não suporta
Se este código não veio diretamente do ecrã do seu contacto, comparem a impressão digital.
Mensagem
Enviar
Em espera
Entregue
Diga olá a %1$s
Não é possível contactar %1$s neste momento. As mensagens em espera são enviadas automaticamente.
%1$s não aceitou as suas mensagens. O seu código já foi adicionado?
As chaves encontradas neste endereço não pertencem a %1$s. Nada foi enviado. Peça um novo código.
Esta mensagem é demasiado longa
Detalhes do contacto
Endereços
Nenhum conhecido
Permitir ligação direta
Mais rápida do que o Tor, mas você e %1$s verão o endereço IP um do outro. Ambos têm de permitir.
Ligações
Oculta onde está e com quem fala. Recomendado.
Encontra contactos na mesma rede, mesmo sem internet. Outras pessoas na rede podem ver que usa esta aplicação.
Encontra contactos a poucos metros, mesmo sem internet. Pessoas próximas podem ver que alguém usa esta aplicação.
Liga pela internet sem Tor, apenas com os contactos que permitir. Eles e os operadores de rede podem ver o seu endereço IP.
Porta
Endereço público (opcional)
Preencha se o seu router encaminhar a porta %1$s para este dispositivo.
Guardar
Ponte do Tor
Use uma ponte se o Tor estiver bloqueado onde está.
Sem ponte
obfs4 integrado
Snowflake integrado
As minhas pontes
Pontes, uma por linha
Obtenha-as em bridges.torproject.org ou com @GetBridgesBot no Telegram.
Esta ponte não é válida
Idioma
Predefinição do sistema
O Onion Messenger está ativo
Os seus contactos podem contactá-lo
Ligação
Apresentada enquanto os seus contactos o podem contactar
Conversas
Perfil
Imagem, chaves e cópia de segurança
Escolher imagem
Remover
Os seus contactos veem esta imagem. É-lhes enviada cifrada.
Os seus contactos veem este nome. É-lhes enviado cifrado.
Funcionamento em segundo plano
As mensagens vêm diretamente do outro telemóvel, por isso esta aplicação tem de continuar contactável. O Android pode suspendê-la para poupar bateria, e então as mensagens chegam tarde ou não chegam. Manter-se ativa gasta um pouco mais de bateria.
A aplicação pode manter-se ativa
O Android pode suspender a aplicação
Permitir que fique ativa
Em telemóveis Samsung
A Samsung também suspende aplicações segundo as suas próprias regras. Nas definições da bateria, abra os limites de utilização em segundo plano e adicione o Onion Messenger às aplicações que nunca são suspensas.
Abrir definições da bateria
Continuar
Cópia de segurança
Exportar ou importar o seu perfil
Exportar perfil
Guarda as suas chaves, nome, imagem, contactos, definições e endereços Tor e I2P num ficheiro cifrado. Quem tiver o ficheiro e a palavra-passe pode lê-lo e fazer-se passar por si.
Importar perfil
Abre um ficheiro criado com «Exportar perfil». Substitui o perfil deste dispositivo.
Escolher ficheiro
Palavra-passe
Pelo menos %1$s caracteres. Não pode ser recuperada se a esquecer.
Repetir palavra-passe
As palavras-passe não coincidem
Incluir mensagens
Desative para guardar apenas o perfil e os contactos. Os ficheiros nunca são incluídos.
Perfil exportado
Palavra-passe errada ou ficheiro danificado
Isto não é uma cópia do Onion Messenger utilizável
Não foi possível ler ou guardar o ficheiro
Use um perfil num só dispositivo de cada vez. Se dois estiverem ligados, as mensagens só chegam a um.
Substituir este perfil?
O perfil, os contactos e as mensagens atuais deste dispositivo perdem-se se não os tiver exportado.
Substituir
Cancelar
Como o Tor, oculta com quem fala. A ligação pode demorar alguns minutos e gasta mais bateria. Útil como segunda via se o Tor falhar.
Mostrar nomes e mensagens nas notificações
Se desativado, as notificações dizem apenas que chegou uma mensagem. Se ativado, outras apps e o histórico de notificações poderão lê-los.
Nova mensagem
Mensagens
Mudar o nome
Só você vê este nome. Deixe vazio para voltar a usar “%1$s”.
Nome
Usa o nome %1$s
Remover contacto
Remover %1$s?
O contacto e todas as mensagens trocadas serão apagados deste dispositivo. Não é possível anular. O contacto não é avisado. Para voltar a escrever-lhe, terá de enviar um novo pedido.
Não há espaço livre suficiente neste dispositivo para os ficheiros de %1$s.
Enviar um ficheiro
Enviar este ficheiro?
O lugar, a data, o dispositivo e outros dados ocultos são removidos da imagem antes do envio.
O ficheiro é enviado tal como está. Documentos e vídeos podem conter dados ocultos, como o seu nome ou um lugar.
A preparar o ficheiro…
Os ficheiros podem ter até %1$s
Ainda não transferido
%1$s de %2$s
Já não está disponível
Transferir
Abrir
Guardar uma cópia
Aqui o ficheiro está cifrado. Uma cópia guardada não está, e a aplicação usada para o abrir pode conservá-lo.
Eliminar ficheiro
Este ficheiro vem de %1$s. Abra-o apenas se o esperava: os ficheiros podem ser nocivos, mesmo vindos de pessoas de confiança.
Nenhuma aplicação neste dispositivo pode abrir este ficheiro
Transferências automáticas
Os ficheiros maiores esperam até tocar em “Transferir”.
Nunca
Até %1$s
Pedidos de contacto
Quem tem o seu código pode pedir para ser adicionado. Nada saberá até que aceite.
Sem pedidos
Permitir pedidos de qualquer pessoa com o meu código
Se desativado, só quem tem um convite pode pedir.
Novo pedido de contacto
Aceitar
Recusar
Recusar todos
Bloquear
Já tem um contacto chamado %1$s. Este pedido vem com outras chaves, por isso pode ser de outra pessoa.
O seu pedido está a caminho. As mensagens para %1$s aguardam até ser aceite.
Mensagem com o pedido (opcional)
Com convite
Não verificado
Verificado
Os ficheiros e imagens de contactos não verificados nunca são transferidos nem mostrados sem que o peça.
Cuidado: surgiram outras chaves para %1$s. Verifique novamente este contacto antes de confiar nele.
Convites
Um código que serve para um único pedido, durante 24 horas. Continua a ser você a decidir se o aceita.
Novo convite
Válido até %1$s
Revogar
Este convite já não é válido
Bloqueados
Desbloquear
Verificar contacto
Compare este número com o que aparece no telemóvel de %1$s, lado a lado ou numa chamada. Se forem iguais, ninguém se intrometeu entre vós.
Número de segurança
Ler antes o código
Marcar como verificado
Remover a verificação
Estamos juntos
Li este código no próprio telemóvel da pessoa. O contacto fica marcado como verificado.
Automático (recomendado)
A app pergunta ao Tor Project que pontes funcionam no seu país e experimenta outro tipo se uma não ligar. O pedido parece a visita a um site comum. O Tor Project e a rede que o transporta veem o seu endereço IP, nunca as suas mensagens.
Encontrar pontes automaticamente
O Tor não consegue ligar
O Tor pode estar bloqueado onde está. Uma ponte pode contornar o bloqueio.
A experimentar outras pontes. Pode demorar alguns minutos. Também pode escolher uma ponte.
Esta ponte pode estar bloqueada onde está. Experimente as pontes automáticas ou outro tipo.
Introduza a sua palavra-passe
Desbloquear
Palavra-passe errada
Demasiadas tentativas. Tente novamente dentro de %1$d s.
Bloqueio e privacidade
Palavra-passe ativa
Sem palavra-passe
Palavra-passe da app
Pedida ao abrir a app e após algum tempo em segundo plano. Sem ela, o seu perfil, os contactos, as mensagens e os ficheiros não podem ser decifrados, nem a partir de uma cópia do armazenamento do telemóvel. Se a esquecer, perde-se tudo: ninguém a pode recuperar.
Definir uma palavra-passe
Alterar palavra-passe
Remover palavra-passe
Palavra-passe atual
Nova palavra-passe
A palavra-passe tem de ser diferente do PIN de emergência
Pedir a palavra-passe
Logo que a app é fechada
Após %1$d min em segundo plano
Bloquear agora
Fecha a app e esquece a chave. Até a palavra-passe ser introduzida de novo, nada pode ser lido e não chegam mensagens.
PIN de emergência
Introduzir este PIN em vez da palavra-passe apaga imediatamente tudo o que está na app: perfil, contactos, mensagens e ficheiros. A app fica então como acabada de instalar. Não pode ser desfeito, e os seus contactos não são avisados.
Definir um PIN de emergência
Alterar o PIN de emergência
Remover o PIN de emergência
PIN de emergência
Repetir PIN
O PIN tem de ser diferente da palavra-passe
Bloquear capturas de ecrã
Também oculta o conteúdo da app na lista de apps recentes.
Ícone da app
Como a app aparece no ecrã inicial. Enquanto estiver disfarçada, as notificações não mostram nomes nem texto. As definições do telemóvel continuam a mostrar o nome verdadeiro.
Calculadora
Notas
Meteorologia
Abra para ver as novidades
A funcionar em segundo plano
O aplicativo de %1$s iniciou uma nova sessão segura. Isso acontece quando o aplicativo é reinstalado, passado para outro telefone ou restaurado de um backup. Se %1$s não fez nada disso, outra pessoa pode ter as chaves: pergunte por outro meio.
OK
Mensagens temporárias
As novas mensagens desta conversa desaparecem dos dois telefones após o tempo escolhido: as enviadas, desde o envio; as recebidas, depois de vistas. %1$s é avisado e também pode mudar isso. Nada impede alguém de fotografar uma mensagem antes.
Desativado
%1$d minutos
1 hora
1 dia
1 semana
As mensagens desaparecem após %1$s
Ocultar esta conversa
A conversa sai da lista e as notificações dela não mostram nome nem texto. Para vê-la de novo, digite o mesmo código em Configurações, Bloqueio e privacidade, Conversas ocultas. Um código esquecido não pode ser recuperado.
Código
Repetir código
Ocultar
Mostrar esta conversa na lista de novo
Conversas ocultas
Digite um código para mostrar as conversas ocultas com ele, até sair do aplicativo por um minuto. O aplicativo nunca diz se um código está certo.
Mostrar
As conversas ocultas estão à vista
Ocultar de novo
Emoji
Teclado
Compartilhar o aplicativo
Passar para alguém, mesmo sem internet
Sem internet
Envia o arquivo de instalação deste aplicativo, %1$s, por Quick Share, Bluetooth, uma conversa ou o que o seu telefone oferecer. Nada passa por nós, então funciona também onde o site está bloqueado.
Enviar o arquivo de instalação
Para quem recebe
Abra o arquivo e permita a instalação quando o Android pedir. Aceite só de alguém de confiança: um arquivo alterado poderia espionar você. Se possível, compare estes números com os da página de download do site ou do telefone de quem enviou. O Android recusa atualizações assinadas com outro certificado.
Certificado de assinatura, SHA-256
Arquivo de instalação %1$s, SHA-256
Calculando…
Com internet
A outra pessoa escaneia este código ou abre o link e baixa o aplicativo do site.
Link
O local, o dispositivo, as datas e outros detalhes ocultos são removidos do vídeo antes do envio. A imagem e o som não mudam.
Detalhes ocultos não removidos
O aplicativo não conseguiu entender este vídeo o suficiente para remover o local, o dispositivo e as datas. Ele pode contê-los. Envie só se isso não puser ninguém em risco.
Enviar como está
Apagar após senhas erradas
Após tantas senhas erradas seguidas, tudo no aplicativo é apagado, como com o PIN de emergência. A tela de bloqueio não avisa, e um erro de digitação também conta.
Após %1$d senhas erradas
Nunca
Passar suas pontes
Onde o Tor está bloqueado, as pontes que funcionam para você podem funcionar para um amigo. Dê-as só a pessoas de confiança: quem as tiver pode denunciá-las para serem bloqueadas.
Elas aparecem aqui quando o Tor se conecta por pontes.
Código QR das pontes
Pontes em uso: %1$d
Enviar a um contato
Enviadas para %1$s
Usar estas pontes
O Tor reiniciará com estas pontes no lugar da sua escolha atual. Use-as só se confiar em quem as enviou: uma ponte vê que você usa o Tor, mas não o que faz.
Usar
Escanear um código QR de pontes
Novas versões
Ativado
A versão %1$s está disponível
Esta é a versão %1$s. O aplicativo não se atualiza sozinho: as novas versões são instaladas à mão, como da primeira vez.
Procurar novas versões
Uma vez por dia, o aplicativo pergunta ao GitHub pelo Tor quais versões saíram. O GitHub vê um usuário do Tor, não você. Nada é baixado.
Ainda não procurado: aguardando o Tor.
Última procura %1$s
Baixe-a do site ou do GitHub, ou peça a alguém que a tenha. Antes de instalar, compare o arquivo e o certificado com estes números. Ela é instalada sobre esta versão e mantém seus dados.
As notas da versão indicam outro certificado de assinatura. Não instale esta versão: talvez não venha de nós. O Android a recusaria como atualização de qualquer forma.
Página de download
Notas da versão
Tirar uma foto no app
Tirar a foto
Trocar de câmera
Foto a enviar
Cobrir rostos
Procurando rostos…
Nenhum rosto encontrado. Rostos de perfil ou distantes podem escapar.
Rostos cobertos: %1$d. Rostos de perfil ou distantes podem escapar.
Arraste sobre qualquer outra coisa para cobri-la; toque em um quadro para removê-lo. A foto é enviada como você a vê, sem detalhes ocultos, e não é salva na galeria.
Desfoque
Preto
Bloqueio rápido
Apagar tudo no app agora? Não é possível desfazer.
Apagar
Conectar um app de pânico?
%1$s pede permissão para acionar a ação de pânico escolhida nas configurações deste app. Outros apps só podem fechá-lo e bloqueá-lo.
Conectar
Botão de pânico
Adicione o bloco “Bloqueio rápido” às configurações rápidas, ou conecte um app de pânico como o Ripple. Qualquer um deles faz isto na hora, sem abrir o app:
Fechar e bloquear
Fechar, bloquear e disfarçar de calculadora, se ainda não estiver disfarçado
Apagar tudo (o bloco pergunta antes)
Sem senha do app, fechar não bloqueia nada.
Nenhum app de pânico conectado. Um app de pânico se conecta pelas próprias configurações.
App de pânico conectado: %1$s
Desconectar
Se o app não for aberto
Se você não abrir o app por estes dias, ele pode enviar uma mensagem que você escreve agora, e apagar tudo. Uma notificação lembra você um dia antes. Abrir o perfil de fachada não conta.
Nunca
Após %1$d dias
Depois, apagar tudo
Um dia após a mensagem, ou na hora sem mensagem. Apagar funciona mesmo com o app bloqueado; a mensagem só sai se o seu perfil estava aberto, sem senha ou desbloqueado.
Mensagem a enviar
Enviada aos contatos escolhidos, assim que o app estiver online.
Mensagem
Ainda não há contatos.
Remover mensagem
Lembretes
Hora de abrir o app de novo.
Perfil de fachada
Um segundo perfil separado, com nome, endereço e contatos próprios, para quando obrigarem você a abrir o app. A senha de fachada, digitada no lugar da sua, abre esse perfil, e lá estas configurações de senhas e apagamento não aparecem. Enquanto ele está aberto, nada chega para o seu próprio perfil. Quem conhece este app pode supor que existe um perfil de fachada.
Criar um perfil de fachada
Começar um novo
Excluir perfil de fachada
Senha de fachada
Deve ser diferente da sua senha e do PIN de emergência
Com uma senha, o app disfarçado abre como uma calculadora, notas ou previsão do tempo que funcionam. Para chegar às suas conversas: na calculadora, digite a senha como número e toque em = (segure = para senha com letras); nas notas, pesquise-a; no tempo, segure o nome da cidade e digite-a como cidade. O PIN de emergência e a senha de fachada também funcionam ali. Um código errado não mostra nada.
Erro
Concluído
Excluir
Título
Nota
Pesquisar notas
Nenhuma nota
Nenhuma nota encontrada
Nova nota
Ensolarado
Parcialmente nublado
Nublado
Chuva
Pancadas de chuva
Escolher uma cidade
Offline · atualizado às %1$s
Cidade
Definir
Defina uma senha acima para que o app disfarçado abra como uma calculadora, notas ou previsão do tempo que funcionam, e não direto nas suas conversas.
Mensagem de voz
Escolha como sua voz soa. Ela é alterada neste telefone, antes do envio; só a voz alterada é enviada.
Voz própria
Mulher
Homem
Criança
Grave
Robô
Torna você difícil de reconhecer para quem não o conhece. Não diante de um especialista: um tom alterado pode ser desfeito em parte, e seu sotaque, jeito de falar e palavras permanecem. Robô é o que mais muda.
Sua própria voz é enviada. Quem a conhece, ou tem uma gravação dela, pode reconhecer você.
Gravar
Parar
Gravando %1$d:%2$02d
Alterando a voz…
Ouvir
Gravar de novo
Não foi possível usar o microfone ou alterar a voz.
Reproduzir
Não pode ser reproduzida
Responder
Você
Não responder
Apagar neste telefone
Apagar para todos
Apagar para todos?
A mensagem é apagada aqui e, assim que a outra pessoa puder ser contatada, também do telefone dela, com o arquivo. O que ela já leu, copiou ou salvou fica com ela, e um aplicativo modificado poderia ignorar o pedido.
Ações da mensagem
Notas pessoais
Só para você. Nunca enviadas, guardadas criptografadas neste telefone e num backup só se ele incluir as mensagens.
Escreva uma nota
Adicionar nota
Emoji
Economizar dados
Fotos de até 1024 pixels, vídeos em 360p a 15 quadros por segundo, voz com qualidade menor. Nos dados móveis, nada é baixado sem perguntar.
Verificar a conexão
O que pode estar atrapalhando
Verifica o que costuma impedir as mensagens, usando só o que o Android e o aplicativo já sabem. Nada é enviado para verificar.
Este telefone
Sem rede
Ligue o Wi-Fi ou os dados móveis. Contatos próximos continuam alcançáveis por Bluetooth, se estiver ligado.
Conectado a %1$s, mas sem internet
O Android não conseguiu acessar a internet nesta rede. Uma página de login, como em hotéis e cafés, ou um bloqueio pode estar atrapalhando. Abra um navegador para ver, ou tente outra rede.
Internet por %1$s
A economia de dados do Android bloqueia o aplicativo em segundo plano
As mensagens então só chegam enquanto o aplicativo está aberto. Nas configurações do Android, permita dados sem restrição para o Onion Messenger.
A otimização de bateria pode atrasar mensagens
O Android pode pôr o aplicativo para dormir, e as mensagens chegam atrasadas.
Relógio automático: %1$s
Relógio ajustado à mão: %1$s
Se a data ou a hora estiverem erradas em mais de cerca de uma hora, o Tor não consegue conectar. Verifique-as, e o fuso horário, ou deixe-as automáticas.
O Tor está tentando há muito tempo, talvez esteja bloqueado aqui. Tente uma ponte.
O Tor está tentando há muito tempo com %1$s. Tente outro tipo de ponte.
Nenhuma conexão está ligada.
Contatos
Nenhum contato ficou fora de alcance ultimamente.
Contatos fora de alcance: %1$d
Os telefones deles podem estar desligados ou offline. As mensagens esperam e seguem assim que for possível alcançá-los.
Dados
Usados pelo aplicativo desde que o telefone foi ligado: %1$s
A economia de dados está ligada: fotos, vídeos e mensagens de voz são enviados ainda menores, e nos dados móveis nada é baixado sem perguntar.
A economia de dados está desligada. Ela pode ser ligada em Dados e transferências.
uma VPN
Wi-Fi
dados móveis
Guia de segurança
Conselhos para ficar seguro
Conselhos curtos para ficar seguro. Fazem parte do aplicativo, então podem ser lidos sem internet.
O que ele protege, e o que não
O Onion Messenger esconde o que você escreve, e para quem, das redes no caminho, e não tem servidor que possa entregar isso. Ele não protege você de um telefone que já tenha programa espião, de alguém que veja sua tela, nem da pessoa para quem você escreve, que pode copiar ou fotografar qualquer coisa. É uma beta experimental que ninguém auditou de forma independente.
Tenha certeza de que é mesmo a pessoa
Qualquer um pode usar qualquer nome. Comparem seus códigos pessoalmente, ou numa ligação em que você reconheça a voz, e marque o contato como verificado. Se o aplicativo avisar que as chaves de um contato verificado mudaram, pergunte por outro meio antes de escrever algo sensível.
Bloqueie o aplicativo
Defina uma senha e faça que seja pedida assim que o aplicativo for fechado. Um PIN de emergência digitado no lugar da senha apaga tudo. O ícone pode parecer uma calculadora, notas ou previsão do tempo; o aplicativo funciona como tal e só abre suas conversas com o seu código.
Se seu telefone puder ser tomado
Use mensagens temporárias nas conversas importantes e apague o que não precisar mais. Adicione o bloco Bloqueio rápido às configurações rápidas para fechar o aplicativo com um toque. Se você puder ser forçado a abrir o aplicativo, um perfil de fachada com contatos inofensivos abre com uma segunda senha. Se talvez não recuperar o telefone, escolha apagar tudo após dias sem abrir o aplicativo.
Fotos, vídeos e voz
Local, aparelho e datas são removidos das fotos e da maioria dos vídeos antes do envio, mas o que eles mostram ainda pode entregar você: rostos, placas de rua, janelas, uniformes. Cubra o que não for necessário. Uma voz alterada dificulta que estranhos reconheçam você, mas não um especialista, e suas palavras e seu jeito de falar permanecem.
Não ser localizado
Tor e I2P não revelam onde você está. Conexões diretas mostram seu endereço de internet ao contato e ficam desligadas até você permiti-las para uma pessoa: nunca as permita para alguém em quem não confie totalmente. Wi-Fi e Bluetooth mostram a quem está perto que alguém usa o aplicativo; ligue-os só quando precisar.
Quando a internet é censurada
Se o Tor não conectar, escolha pontes automáticas ou Snowflake nas configurações de pontes e abra a verificação da conexão. Sem internet, contatos próximos ainda podem escrever por Wi-Fi ou Bluetooth, e o aplicativo e pontes que funcionam podem passar de telefone em telefone.
Obtenha o aplicativo com segurança
Instale-o só pelo site oficial, pelo GitHub ou por alguém de confiança, e compare a impressão digital do certificado mostrada em Compartilhar o aplicativo. Uma cópia de outro lugar pode ter sido alterada. Proteja os backups com uma senha forte e não os guarde no próprio telefone.
Seu telefone
Mantenha o Android atualizado, use bloqueio de tela e não instale aplicativos de que não precisa. Aplicativos que podem ler a tela, como teclados de fabricantes desconhecidos ou ferramentas de acessibilidade, também podem ler suas mensagens.
Dados e transferências
Envio de fotos, vídeos e voz
Normal
Fotos de até 1600 pixels, vídeos em 480p, voz clara. Mais que suficiente para a tela de um telefone.
Original
Fotos e vídeos como estão, só sem os dados ocultos. Usa mais dados.
É enviada menor, no tamanho escolhido acima.
Primeiro é reduzido, o que pode levar um minuto. Mantenha a conversa aberta enquanto isso.
Enviar original
Não foi possível reduzir o vídeo
Este telefone não conseguiu codificá-lo de novo. Ele pode ser enviado como está, ainda sem dados ocultos, mas usa mais dados.
Foto
Vídeo
Com som
Sem som
Começar a gravar
Parar de gravar
Enviar este vídeo?
Gravado no aplicativo e nunca salvo na galeria. Local, aparelho e datas são removidos antes do envio.
Cobrir rostos no vídeo
Procurando rostos… %1$d%%
Rostos encontrados em %1$d de %2$d momentos. Rostos de perfil, virados ou distantes podem escapar: marque-os à mão.
Nenhum rosto encontrado. Rostos de perfil, virados ou distantes podem escapar: marque-os à mão.
Deslize para conferir qualquer momento como será enviado. Arraste para cobrir uma área no vídeo inteiro; toque num quadro para descobri-la.
Desfocar tudo menos uma área
Arraste sobre a área que deve ficar nítida. Todo o resto é desfocado, e os rostos nela continuam cobertos.
O menor
Imagens até 800 pixels, vídeos em 240p a 12 quadros por segundo, voz na qualidade mais baixa, para conexões lentas, bloqueadas ou caras. Nos dados móveis, nada é baixado sem perguntar.
Cerca de %1$s
Ligar
As chamadas precisam do microfone. Você pode permitir nas configurações do Android para o app.
Chamando…
Tocando…
Chamada recebida
Atender
Recusar
Desligar
Silenciar
Alto-falante
Por %1$s
o Wi-Fi local
a internet
Chamada encerrada
Recusada
Ocupado
Sem resposta
Inacessível agora
Conexão perdida
Chamada perdida
Chamadas
Chamada em andamento
Chamada em andamento
Quem está ligando aparece no app.
Voz: %1$s
Chamada efetuada
Cancelada
O que a outra pessoa vê
Procurando rostos…
Sem a câmera, a outra pessoa só ouve você.
Ligar câmera
Desligar câmera
Trocar câmera
Rostos: %1$s
Desfocar tudo menos o centro
Rostos virados ou distantes podem escapar. Sua imagem no canto é exatamente o que é enviado.
Sem cobrir
Adicionar arquivo ou foto
Câmera
Trocar'''
T['ru']='''Назад
Не удаётся открыть ваши данные
Не удалось прочитать зашифрованное хранилище на этом устройстве. Ничего не удалено и не перезаписано.
Добро пожаловать в Onion Messenger
Сообщения передаются напрямую между устройствами. Нет ни учётной записи, ни сервера. Выберите имя, которое увидят ваши контакты.
Это экспериментальная бета-версия, не прошедшая независимый аудит. Не полагайтесь на неё, если от секретности зависит ваша безопасность.
Ваше имя
Создать профиль
Wi-Fi
Bluetooth
Прямой IP
Выключено
Подключение: %1$d %%
Нет сети
Включено
Включите Bluetooth и разрешите доступ
Не поддерживается на этом устройстве
Ошибка: %1$s
Вы не в сети
Подключиться
Отключиться
Все подключения выключены в настройках
Настройки
Контактов пока нет
Поделитесь своим кодом или добавьте код другого человека. Писать друг другу можно, когда запрос будет принят.
Мой код
Добавить контакт
Сообщений пока нет
Вы: %1$s
Дайте контакту отсканировать код или отправьте его по каналу, которому вы оба доверяете.
У вас пока нет адреса. До первого подключения к Tor или I2P этот код работает только поблизости, по Wi-Fi или Bluetooth.
QR-код с вашим кодом контакта
Ваш адрес
Отпечаток ключей
Копировать
Поделиться
Код контакта Onion Messenger
Добавить мой IP-адрес
Любой, кто увидит этот код, узнает ваш IP-адрес.
Сканировать QR-код
Наведите камеру на код вашего контакта
Код контакта
Это недействительный код контакта
Это ваш собственный код
Этот контакт использует только подключения, которые эта версия не поддерживает
Если код получен не прямо с экрана вашего контакта, сверьте с ним отпечаток.
Сообщение
Отправить
Ожидает
Доставлено
Поздоровайтесь: %1$s
Контакт %1$s сейчас недоступен. Ожидающие сообщения отправятся автоматически.
Контакт %1$s не принимает ваши сообщения. Ваш код уже добавлен?
Ключи по этому адресу не принадлежат контакту %1$s. Ничего не отправлено. Попросите новый код.
Сообщение слишком длинное
Сведения о контакте
Адреса
Неизвестны
Разрешить прямое подключение
Быстрее, чем Tor, но вы и %1$s увидите IP-адреса друг друга. Разрешить должны вы оба.
Подключения
Скрывает, где вы находитесь и с кем общаетесь. Рекомендуется.
Находит контакты в той же сети, даже без интернета. Другие в этой сети могут видеть, что вы используете приложение.
Находит контакты в нескольких метрах, даже без интернета. Люди рядом могут видеть, что кто-то использует приложение.
Подключается через интернет без Tor, только с разрешёнными вами контактами. Они и операторы сети видят ваш IP-адрес.
Порт
Публичный адрес (необязательно)
Заполните, если ваш роутер перенаправляет порт %1$s на это устройство.
Сохранить
Мост Tor
Используйте мост, если Tor у вас заблокирован.
Без моста
Встроенный obfs4
Встроенный Snowflake
Свои мосты
Мосты, по одному в строке
Их можно получить на bridges.torproject.org или у @GetBridgesBot в Telegram.
Это недействительный мост
Язык
Как в системе
Onion Messenger работает
Ваши контакты могут связаться с вами
Подключение
Показывается, пока контакты могут с вами связаться
Чаты
Профиль
Фото, ключи и резервная копия
Выбрать изображение
Удалить
Ваши контакты видят это изображение. Оно отправляется им в зашифрованном виде.
Ваши контакты видят это имя. Оно отправляется им в зашифрованном виде.
Работа в фоновом режиме
Сообщения приходят прямо с другого телефона, поэтому приложение должно оставаться на связи. Android может усыпить его для экономии заряда, и тогда сообщения приходят с опозданием или не приходят вовсе. Постоянная работа расходует немного больше заряда.
Приложение может оставаться активным
Android может усыпить приложение
Разрешить оставаться активным
На телефонах Samsung
Samsung также усыпляет приложения по собственным правилам. В настройках батареи откройте ограничения использования в фоновом режиме и добавьте Onion Messenger в список приложений, которые никогда не переходят в спящий режим.
Открыть настройки батареи
Продолжить
Резервная копия
Экспорт или импорт профиля
Экспортировать профиль
Сохраняет ключи, имя, изображение, контакты, настройки и адреса Tor и I2P в одном зашифрованном файле. Любой, у кого есть файл и пароль, сможет прочитать его и выдавать себя за вас.
Импортировать профиль
Открывает файл, созданный через «Экспортировать профиль». Он заменит профиль на этом устройстве.
Выбрать файл
Пароль
Не менее %1$s символов. Забытый пароль восстановить нельзя.
Повторите пароль
Пароли не совпадают
Включить сообщения
Выключите, чтобы сохранить только профиль и контакты. Файлы никогда не включаются.
Профиль экспортирован
Неверный пароль или файл повреждён
Это не подходящая резервная копия Onion Messenger
Не удалось прочитать или сохранить файл
Используйте профиль только на одном устройстве. Если в сети сразу два, сообщения придут лишь на одно.
Заменить этот профиль?
Текущие профиль, контакты и сообщения на этом устройстве будут потеряны, если вы их не экспортировали.
Заменить
Отмена
Как и Tor, скрывает, с кем вы общаетесь. Подключение может занять несколько минут и расходует больше заряда. Полезно как запасной путь, если Tor не работает.
Показывать имена и сообщения в уведомлениях
Если выключено, уведомления лишь сообщают о новом сообщении. Если включено, их смогут прочитать другие приложения, они могут остаться и в истории уведомлений.
Новое сообщение
Сообщения
Переименовать
Это имя видите только вы. Оставьте поле пустым, чтобы вернуть «%1$s».
Имя
Называет себя %1$s
Удалить контакт
Удалить контакт %1$s?
Контакт и вся переписка с ним будут удалены с этого устройства. Отменить это нельзя. Контакт не получит уведомления. Чтобы снова писать вам, ему придётся отправить новый запрос.
На этом устройстве недостаточно места для файлов от %1$s.
Отправить файл
Отправить этот файл?
Место, время, устройство и другие скрытые сведения удаляются из изображения перед отправкой.
Файл отправляется без изменений. Документы и видео могут содержать скрытые сведения, например ваше имя или место.
Подготовка файла…
Размер файла — не более %1$s
Ещё не загружено
%1$s из %2$s
Больше не доступен
Загрузить
Открыть
Сохранить копию
Здесь файл зашифрован. Сохранённая копия не зашифрована, а приложение, в котором вы его откроете, может оставить его у себя.
Удалить файл
Отправитель файла: %1$s. Открывайте его, только если ждали: файлы могут быть вредоносными, даже от тех, кому вы доверяете.
На этом устройстве нет приложения для этого файла
Автоматическая загрузка
Файлы большего размера ждут, пока вы не нажмёте «Загрузить».
Никогда
До %1$s
Запросы на добавление
Те, у кого есть ваш код, могут попросить добавить их. Пока вы не примете запрос, они ничего не узнают.
Запросов нет
Разрешить запросы всем, у кого есть мой код
Если выключено, запрос могут отправить только приглашённые.
Новый запрос на добавление
Принять
Отклонить
Отклонить все
Заблокировать
У вас уже есть контакт с именем %1$s. Этот запрос пришёл с другими ключами, поэтому может быть от другого человека.
Ваш запрос отправляется. Сообщения для %1$s подождут, пока его не примут.
Сообщение к запросу (необязательно)
По приглашению
Не проверен
Проверен
Файлы и изображения от непроверенных контактов никогда не загружаются и не показываются без вашей просьбы.
Осторожно: для %1$s появились другие ключи. Проверьте этот контакт заново, прежде чем доверять ему.
Приглашения
Код действует для одного запроса в течение 24 часов. Принимать ли его, по-прежнему решаете вы.
Новое приглашение
Действует до %1$s
Отозвать
Это приглашение больше не действует
Заблокированные
Разблокировать
Проверить контакт
Сравните этот номер с номером на телефоне %1$s, рядом или по телефону. Если они совпадают, между вами никого нет.
Номер безопасности
Сканировать код собеседника
Отметить как проверенный
Снять отметку о проверке
Мы рядом
Код отсканирован прямо с телефона этого человека. Контакт будет отмечен как проверенный.
Автоматически (рекомендуется)
Приложение спрашивает у Tor Project, какие мосты работают в вашей стране, и пробует другой тип, если один не подключается. Запрос выглядит как посещение обычного сайта. Tor Project и сеть, которая его передаёт, видят ваш IP-адрес, но никогда не видят сообщения.
Найти мосты автоматически
Tor не может подключиться
Возможно, Tor у вас заблокирован. Мост может обойти блокировку.
Пробуем другие мосты. Это может занять несколько минут. Можно также выбрать мост самостоятельно.
Возможно, этот мост у вас заблокирован. Попробуйте автоматические мосты или другой тип.
Введите пароль
Разблокировать
Неверный пароль
Слишком много попыток. Повторите через %1$d с.
Блокировка и конфиденциальность
Пароль включён
Без пароля
Пароль приложения
Запрашивается при открытии приложения и после некоторого времени в фоне. Без него профиль, контакты, сообщения и файлы нельзя расшифровать, даже из копии памяти телефона. Если вы его забудете, всё будет потеряно: восстановить его никто не сможет.
Задать пароль
Изменить пароль
Удалить пароль
Текущий пароль
Новый пароль
Пароль должен отличаться от экстренного PIN-кода
Запрашивать пароль
Сразу после закрытия приложения
Через %1$d мин в фоне
Заблокировать сейчас
Закрывает приложение и забывает ключ. Пока пароль не введён снова, ничего нельзя прочитать и сообщения не приходят.
Экстренный PIN-код
Ввод этого PIN-кода вместо пароля сразу стирает всё в приложении: профиль, контакты, сообщения и файлы. После этого приложение выглядит только что установленным. Отменить это нельзя, и ваши контакты ничего не узнают.
Задать экстренный PIN-код
Изменить экстренный PIN-код
Удалить экстренный PIN-код
Экстренный PIN-код
Повторите PIN-код
PIN-код должен отличаться от пароля
Запретить скриншоты
Также скрывает содержимое приложения в списке недавних приложений.
Значок приложения
Как приложение выглядит на главном экране. Пока оно замаскировано, уведомления не показывают имён и текста. В настройках телефона по-прежнему видно настоящее название.
Калькулятор
Заметки
Погода
Откройте, чтобы увидеть новое
Работает в фоне
Приложение %1$s начало новый защищённый сеанс. Так бывает после переустановки приложения, переноса на другой телефон или восстановления из резервной копии. Если %1$s ничего из этого не делал(а), возможно, ключи есть у кого-то другого: спросите другим способом.
ОК
Исчезающие сообщения
Новые сообщения в этом чате исчезают с обоих телефонов через выбранное время: отправленные — сразу после отправки, полученные — после просмотра. %1$s получит уведомление и тоже может это изменить. Ничто не мешает заранее сфотографировать сообщение.
Выключено
%1$d минут
1 час
1 день
1 неделя
Сообщения исчезают через %1$s
Скрыть этот чат
Чат пропадает из списка, а уведомления о нём не показывают ни имени, ни текста. Чтобы снова увидеть его, введите тот же код в «Настройки», «Блокировка и конфиденциальность», «Скрытые чаты». Забытый код восстановить нельзя.
Код
Повторите код
Скрыть
Снова показывать этот чат в списке
Скрытые чаты
Введите код, чтобы показать скрытые под ним чаты, пока вы не выйдете из приложения на минуту. Приложение никогда не сообщает, верен ли код.
Показать
Скрытые чаты показаны
Скрыть снова
Эмодзи
Клавиатура
Поделиться приложением
Передать кому-то, даже без интернета
Без интернета
Отправляет установочный файл этого приложения, %1$s, через Quick Share, Bluetooth, чат или другой способ, который предлагает телефон. Ничего не проходит через нас, поэтому это работает и там, где сайт заблокирован.
Отправить установочный файл
Для того, кто получает
Откройте файл и разрешите установку, когда Android спросит. Принимайте его только от того, кому доверяете: изменённый файл может шпионить за вами. По возможности сравните эти числа с указанными на странице загрузки сайта или на телефоне отправителя. Android отклоняет обновления, подписанные другим сертификатом.
Сертификат подписи, SHA-256
Установочный файл %1$s, SHA-256
Вычисляется…
С интернетом
Другой человек сканирует этот код или открывает ссылку и скачивает приложение с сайта.
Ссылка
Место, устройство, даты и другие скрытые сведения удаляются из видео перед отправкой. Изображение и звук не меняются.
Скрытые сведения не удалены
Приложение не смогло разобрать это видео настолько, чтобы удалить место, устройство и даты. Они могут в нём остаться. Отправляйте его, только если это никого не подвергнет опасности.
Отправить как есть
Стирать после неверных паролей
После стольких неверных паролей подряд всё в приложении стирается, как при экстренном PIN-коде. Экран блокировки об этом не сообщает, и опечатка тоже считается.
После %1$d неверных паролей
Никогда
Передать свои мосты
Там, где Tor заблокирован, мосты, которые работают у вас, могут сработать и у друга. Давайте их только тем, кому доверяете: у кого они есть, может сообщить о них для блокировки.
Они появятся здесь, когда Tor подключится через мосты.
QR-код мостов
Используется мостов: %1$d
Отправить контакту
Отправлено: %1$s
Использовать эти мосты
Tor перезапустится с этими мостами вместо текущего выбора. Используйте их, только если доверяете отправителю: мост видит, что вы пользуетесь Tor, но не что вы делаете.
Использовать
Сканировать QR-код с мостами
Новые версии
Вкл.
Доступна версия %1$s
Это версия %1$s. Приложение не обновляется само: новые версии устанавливаются вручную, как в первый раз.
Искать новые версии
Раз в день приложение спрашивает у GitHub через Tor, какие версии вышли. GitHub видит пользователя Tor, а не вас. Ничего не скачивается.
Ещё не проверялось: ожидание Tor.
Последняя проверка %1$s
Скачайте её с сайта или GitHub или попросите у того, у кого она есть. Перед установкой сравните файл и сертификат с этими числами. Она устанавливается поверх этой версии и сохраняет ваши данные.
В примечаниях к выпуску указан другой сертификат подписи. Не устанавливайте эту версию: возможно, она не от нас. Android всё равно отклонил бы её как обновление.
Страница загрузки
Примечания к выпуску
Сделать снимок в приложении
Сделать снимок
Сменить камеру
Снимок для отправки
Скрыть лица
Поиск лиц…
Лица не найдены. Лица в профиль или вдалеке могут быть пропущены.
Скрыто лиц: %1$d. Лица в профиль или вдалеке могут быть пропущены.
Проведите пальцем по чему-то ещё, чтобы скрыть это; коснитесь рамки, чтобы убрать её. Снимок отправляется таким, каким вы его видите, без скрытых данных, и не сохраняется в галерее.
Размытие
Чёрный
Быстрая блокировка
Стереть сейчас всё в приложении? Это необратимо.
Стереть
Подключить приложение тревоги?
%1$s просит разрешения запускать действие тревоги, выбранное в настройках этого приложения. Другие приложения могут только закрыть и заблокировать его.
Подключить
Кнопка тревоги
Добавьте плитку «Быстрая блокировка» в быстрые настройки или подключите приложение тревоги, например Ripple. Любое из них сразу сделает следующее, не открывая приложение:
Закрыть и заблокировать
Закрыть, заблокировать и замаскировать под калькулятор, если маскировки ещё нет
Стереть всё (плитка сначала спросит)
Без пароля приложения закрытие ничего не блокирует.
Приложение тревоги не подключено. Оно подключается из своих собственных настроек.
Подключённое приложение тревоги: %1$s
Отключить
Если приложение не открывают
Если вы не откроете приложение столько дней, оно может отправить сообщение, написанное сейчас, и стереть всё. За день до этого придёт уведомление-напоминание. Открытие прикрывающего профиля не считается.
Никогда
Через %1$d дн.
Затем стереть всё
Через день после сообщения или сразу, если его нет. Стирание работает и при заблокированном приложении; сообщение уйдёт, только если ваш профиль был открыт — без пароля или после разблокировки.
Сообщение для отправки
Отправляется выбранным контактам, как только приложение будет в сети.
Сообщение
Контактов пока нет.
Удалить сообщение
Напоминания
Пора снова открыть приложение.
Прикрывающий профиль
Второй, отдельный профиль со своим именем, адресом и контактами — на случай, если вас заставят открыть приложение. Его открывает прикрывающий пароль, введённый вместо вашего, и в нём нет этих настроек паролей и стирания. Пока он открыт, для вашего настоящего профиля ничего не приходит. Тот, кто знает это приложение, может догадаться, что прикрывающий профиль существует.
Создать прикрывающий профиль
Создать заново
Удалить прикрывающий профиль
Прикрывающий пароль
Должен отличаться от вашего пароля и экстренного PIN-кода
С паролем замаскированное приложение открывается как работающий калькулятор, заметки или погода. Чтобы попасть в чаты: в калькуляторе введите пароль как число и нажмите = (удерживайте = для пароля с буквами); в заметках найдите его поиском; в погоде удерживайте название города и введите пароль как город. Экстренный PIN и прикрывающий пароль там тоже работают. Неверный код ничего не показывает.
Ошибка
Готово
Удалить
Заголовок
Заметка
Поиск заметок
Заметок нет
Заметки не найдены
Новая заметка
Солнечно
Переменная облачность
Облачно
Дождь
Ливни
Выберите город
Нет сети · обновлено в %1$s
Город
Готово
Задайте выше пароль приложения, чтобы замаскированное приложение открывалось как работающий калькулятор, заметки или погода, а не сразу в чатах.
Голосовое сообщение
Выберите, как будет звучать голос. Он изменяется на этом телефоне до отправки; отправляется только изменённый голос.
Свой голос
Женщина
Мужчина
Ребёнок
Низкий
Робот
Незнакомым людям будет трудно вас узнать. Не против эксперта: изменённую высоту можно частично вернуть, а акцент, манера речи и слова остаются. Робот меняет сильнее всего.
Отправляется ваш собственный голос. Тот, кто его знает или имеет запись, может вас узнать.
Записать
Стоп
Запись %1$d:%2$02d
Голос изменяется…
Прослушать
Записать заново
Не удалось использовать микрофон или изменить голос.
Воспроизвести
Не удаётся воспроизвести
Ответить
Вы
Не отвечать
Удалить на этом телефоне
Удалить у всех
Удалить у всех?
Сообщение удаляется здесь и, как только собеседник будет доступен, на его телефоне тоже, вместе с файлом. То, что он уже прочитал, скопировал или сохранил, останется у него, а изменённое приложение может проигнорировать запрос.
Действия с сообщением
Личные заметки
Только для вас. Никогда не отправляются, хранятся зашифрованными на этом телефоне и попадают в резервную копию, только если в неё включены сообщения.
Напишите заметку
Добавить заметку
Эмодзи
Экономия данных
Снимки до 1024 пикселей, видео в 360p с частотой 15 кадров в секунду, голос в более низком качестве. В мобильной сети ничего не загружается без запроса.
Проверка соединения
Что может мешать
Проверяет, что обычно мешает сообщениям, используя только то, что уже знают Android и приложение. Для проверки ничего не отправляется.
Этот телефон
Нет сети
Включите Wi-Fi или мобильные данные. Контакты поблизости по-прежнему доступны по Bluetooth, если он включён.
Подключено к %1$s, но без интернета
Android не смог выйти в интернет в этой сети. Возможно, мешает страница входа, как в гостиницах и кафе, или блокировка. Откройте браузер, чтобы проверить, или попробуйте другую сеть.
Интернет через %1$s
Экономия трафика Android блокирует приложение в фоне
Тогда сообщения приходят, только пока приложение открыто. В настройках Android разрешите Onion Messenger неограниченный трафик.
Оптимизация батареи может задерживать сообщения
Android может усыплять приложение, и тогда сообщения приходят с опозданием.
Часы настраиваются автоматически: %1$s
Часы настроены вручную: %1$s
Если дата или время отличаются от верных больше чем примерно на час, Tor не сможет подключиться. Проверьте их и часовой пояс или включите автоматическую настройку.
Tor пытается подключиться уже давно, возможно, здесь он заблокирован. Попробуйте мост.
Tor давно пытается подключиться через %1$s. Попробуйте другой вид моста.
Ни одно соединение не включено.
Контакты
В последнее время все контакты были доступны.
Недоступных контактов: %1$d
Возможно, их телефоны выключены или не в сети. Сообщения ждут и уходят, как только до них можно достучаться.
Данные
Использовано приложением с момента включения телефона: %1$s
Экономия данных включена: снимки, видео и голосовые сообщения отправляются ещё меньшего размера, а в мобильной сети ничего не загружается без запроса.
Экономия данных выключена. Её можно включить в разделе «Данные и загрузки».
VPN
Wi-Fi
мобильную сеть
Памятка по безопасности
Советы, как оставаться в безопасности
Короткие советы, как оставаться в безопасности. Они встроены в приложение и читаются без интернета.
Что оно защищает, а что нет
Onion Messenger скрывает от промежуточных сетей, что и кому вы пишете, и у него нет сервера, который мог бы это выдать. Он не защитит от телефона, на котором уже стоит шпионская программа, от того, кто видит ваш экран, и от собеседника, который может всё скопировать или сфотографировать. Это экспериментальная бета-версия, которую никто независимо не проверял.
Убедитесь, что это действительно они
Любой может назваться любым именем. Сравните коды лично или во время звонка, где вы узнаёте голос, и отметьте контакт как проверенный. Если приложение предупреждает, что ключи проверенного контакта изменились, спросите его другим способом, прежде чем писать что-то важное.
Заблокируйте приложение
Задайте пароль приложения и включите запрос сразу после закрытия. Экстренный PIN, введённый вместо пароля, стирает всё. Значок может выглядеть как калькулятор, заметки или погода; приложение тогда так и работает и открывает чаты только по вашему коду.
Если телефон могут отобрать
Используйте исчезающие сообщения в важных чатах и удаляйте то, что больше не нужно. Добавьте плитку «Быстрая блокировка» в быстрые настройки, чтобы закрывать приложение одним касанием. Если вас могут заставить открыть приложение, прикрывающий профиль с безобидными контактами открывается вторым паролем. Если вы можете не вернуть телефон, выберите стирание после нескольких дней без открытия приложения.
Фото, видео и голос
Место, устройство и даты удаляются из фото и большинства видео перед отправкой, но то, что на них видно, всё равно может вас выдать: лица, таблички, окна, форма. Закрывайте всё лишнее. Изменённый голос мешает узнать вас посторонним, но не эксперту, а ваши слова и манера речи остаются.
Чтобы вас не нашли
Tor и I2P не раскрывают, где вы находитесь. Прямые соединения показывают контакту ваш интернет-адрес и выключены, пока вы не разрешите их для конкретного человека: никогда не разрешайте их тому, кому не доверяете полностью. Wi-Fi и Bluetooth показывают людям рядом, что кто-то пользуется приложением; включайте их только при необходимости.
Если интернет цензурируется
Если Tor не подключается, выберите в настройках мостов автоматические мосты или Snowflake и откройте проверку соединения. Без интернета контакты поблизости всё равно могут писать через Wi-Fi или Bluetooth, а приложение и рабочие мосты можно передавать с телефона на телефон.
Как безопасно получить приложение
Устанавливайте его только с официального сайта, с GitHub или от того, кому доверяете, и сверяйте отпечаток сертификата в разделе «Поделиться приложением». Копия из другого места может быть изменена. Защищайте резервные копии надёжным паролем и не храните их на самом телефоне.
Ваш телефон
Обновляйте Android, используйте блокировку экрана и не ставьте ненужных приложений. Приложения, которые могут читать экран, например клавиатуры неизвестных производителей или средства специальных возможностей, могут читать и ваши сообщения.
Данные и загрузки
Отправка снимков, видео и голоса
Обычно
Снимки до 1600 пикселей, видео в 480p, чёткий голос. Более чем достаточно для экрана телефона.
Оригинал
Снимки и видео как есть, только без скрытых сведений. Расходует больше всего данных.
Отправляется уменьшенным, в размере, выбранном выше.
Сначала видео будет уменьшено, это может занять минуту. Не закрывайте пока чат.
Отправить оригинал
Не удалось уменьшить видео
Этот телефон не смог перекодировать его. Можно отправить как есть, по-прежнему без скрытых сведений, но это расходует больше данных.
Фото
Видео
Со звуком
Без звука
Начать запись
Остановить запись
Отправить это видео?
Снято в приложении и не сохраняется в галерее. Место, устройство и даты удаляются перед отправкой.
Скрыть лица на видео
Поиск лиц… %1$d%%
Лица найдены в %1$d моментах из %2$d. Лица в профиль, отвёрнутые или далёкие могут быть пропущены: отметьте их вручную.
Лица не найдены. Лица в профиль, отвёрнутые или далёкие могут быть пропущены: отметьте их вручную.
Двигайте ползунок, чтобы проверить любой момент так, как он будет отправлен. Проведите, чтобы скрыть область на всём видео; нажмите на рамку, чтобы убрать её.
Размыть всё, кроме одной области
Проведите по области, которая останется чёткой. Всё остальное размывается, а лица в ней всё равно скрыты.
Минимальный
Фото до 800 пикселей, видео 240p и 12 кадров в секунду, голос в самом низком качестве — для медленных, заблокированных или дорогих соединений. По мобильной сети ничего не загружается без вопроса.
Около %1$s
Позвонить
Для звонков нужен микрофон. Его можно разрешить в настройках Android для приложения.
Вызов…
Звонит…
Входящий звонок
Ответить
Отклонить
Завершить
Без звука
Динамик
Через %1$s
локальный Wi-Fi
интернет
Звонок завершён
Отклонён
Занято
Нет ответа
Сейчас недоступен
Связь потеряна
Пропущенный звонок
Звонки
Текущий звонок
Идёт звонок
Кто звонит, видно в приложении.
Голос: %1$s
Исходящий звонок
Отменён
Что видит собеседник
Поиск лиц…
Без камеры собеседник только слышит вас.
Включить камеру
Выключить камеру
Сменить камеру
Лица: %1$s
Размыть всё, кроме середины
Отвёрнутые или далёкие лица могут быть пропущены. Ваше изображение в углу — именно то, что отправляется.
Не закрыты
Добавить файл или фото
Камера
Сменить'''
T['zh']='''返回
无法打开您的数据
无法读取此设备上的加密存储。没有任何内容被删除或覆盖。
欢迎使用 Onion Messenger
消息在设备之间直接传送，没有账号，也没有服务器。请选择联系人将看到的名字。
这是未经独立审计的实验性测试版。如果您的安全取决于保密，请不要依赖它。
您的名字
创建个人资料
Wi-Fi
蓝牙
直连 IP
关闭
正在连接：%1$d%%
无网络
开启
请打开蓝牙并允许访问
此设备不支持
错误：%1$s
您处于离线状态
连接
断开连接
所有连接方式都已在设置中关闭
设置
还没有联系人
分享您的代码，或添加他人的代码。请求被接受后即可互发消息。
我的代码
添加联系人
还没有消息
您：%1$s
让联系人扫描此代码，或通过双方都信任的渠道发送。
您还没有地址。在首次连接 Tor 或 I2P 之前，此代码只能在附近通过 Wi-Fi 或蓝牙使用。
包含您的联系人代码的二维码
您的地址
密钥指纹
复制
分享
Onion Messenger 联系人代码
包含我的 IP 地址
任何看到此代码的人都会知道您的 IP 地址。
扫描二维码
将相机对准联系人的代码
联系人代码
这不是有效的联系人代码
这是您自己的代码
此联系人只使用本版本不支持的连接方式
如果此代码不是直接来自联系人的屏幕，请与对方核对指纹。
消息
发送
等待中
已送达
向 %1$s 打个招呼
目前无法联系到 %1$s。等待中的消息会自动发送。
%1$s 未接受您的消息。对方添加您的代码了吗？
在此地址找到的密钥不属于 %1$s。未发送任何内容。请向对方索取新代码。
此消息太长
联系人详情
地址
无已知地址
允许直接连接
比 Tor 更快，但您和 %1$s 会看到彼此的 IP 地址。双方都必须允许。
连接方式
隐藏您的位置和通信对象。推荐使用。
查找同一网络中的联系人，无需互联网。网络中的其他人可以看到您在使用此应用。
查找几米之内的联系人，无需互联网。附近的人可以看到有人在使用此应用。
不经 Tor 通过互联网连接，仅限您允许的联系人。对方和网络运营商可以看到您的 IP 地址。
端口
公网地址（可选）
如果路由器将端口 %1$s 转发到此设备，请填写。
保存
Tor 网桥
如果您所在地区封锁了 Tor，请使用网桥。
不使用网桥
内置 obfs4
内置 Snowflake
我自己的网桥
网桥，每行一个
可从 bridges.torproject.org 或 Telegram 上的 @GetBridgesBot 获取。
这不是有效的网桥
语言
跟随系统
Onion Messenger 正在运行
联系人可以联系到您
连接
在联系人可以联系到您时显示
聊天
个人资料
头像、密钥和备份
选择图片
移除
联系人会看到此图片。图片以加密方式发送给他们。
联系人会看到此名称。名称以加密方式发送给他们。
后台运行
消息直接来自对方的手机，因此本应用必须保持可连接。Android 可能会为了省电而让它休眠，这时消息会延迟到达，甚至无法到达。保持运行会多消耗少量电量。
应用可以保持运行
Android 可能会让应用休眠
允许保持运行
在三星手机上
三星还会按自己的规则让应用休眠。请在电池设置中打开后台使用限制，并将 Onion Messenger 添加到从不休眠的应用中。
打开电池设置
继续
备份
导出或导入您的个人资料
导出个人资料
将您的密钥、名字、头像、联系人、设置以及 Tor 和 I2P 地址保存到一个加密文件中。任何拥有该文件和密码的人都能读取它并冒充您。
导入个人资料
打开用“导出个人资料”创建的文件。它会替换此设备上的个人资料。
选择文件
密码
至少 %1$s 个字符。忘记后无法找回。
重复密码
两次输入的密码不一致
包含消息
关闭后仅保存个人资料和联系人。文件始终不包含在内。
个人资料已导出
密码错误或文件已损坏
这不是可用的 Onion Messenger 备份
无法读取或保存文件
同一时间只在一台设备上使用同一个人资料。如果两台同时在线，消息只会到达其中一台。
替换此个人资料？
如果尚未导出，此设备上当前的个人资料、联系人和消息将会丢失。
替换
取消
与 Tor 一样，可隐藏您与谁交谈。连接可能需要几分钟，耗电更多。Tor 无法使用时可作为第二条途径。
在通知中显示名字和消息
关闭时，通知只提示有新消息。开启时，其他应用和通知历史记录可能会读到这些内容。
新消息
消息
重命名
只有您能看到这个名字。留空则恢复使用“%1$s”。
名字
对方自称 %1$s
删除联系人
删除 %1$s？
该联系人以及与其的所有消息将从此设备上删除，且无法撤销。对方不会收到通知。若要再次给您发消息，对方需要发送新的请求。
此设备的可用空间不足，无法接收 %1$s 的文件。
发送文件
发送此文件？
发送前会从图片中移除地点、时间、设备等隐藏信息。
文件将原样发送。文档和视频可能包含隐藏信息，例如您的姓名或地点。
正在准备文件…
文件大小上限为 %1$s
尚未下载
%1$s / %2$s
不再可用
下载
打开
保存副本
文件在此处是加密的。保存的副本不加密，用来打开它的应用也可能保留它。
删除文件
此文件来自 %1$s。仅在您预期收到时才打开：即使来自您信任的人，文件也可能有害。
此设备上没有可打开此文件的应用
自动下载
更大的文件会等您点按“下载”。
从不
不超过 %1$s
联系人请求
拥有您代码的人可以请求添加您。在您接受之前，对方不会得知任何信息。
没有请求
允许任何拥有我代码的人发送请求
关闭后，只有收到邀请的人才能发送请求。
新的联系人请求
接受
拒绝
全部拒绝
屏蔽
您已有名为 %1$s 的联系人。此请求使用不同的密钥，因此可能来自其他人。
您的请求正在发送。发给 %1$s 的消息会等到对方接受后送达。
随请求附上的消息（可选）
已邀请
未验证
已验证
未经您要求，绝不会下载或显示未验证联系人的文件和图片。
注意：%1$s 出现了不同的密钥。请重新验证此联系人后再信任。
邀请
仅可用于一次请求的代码，24 小时内有效。是否接受仍由您决定。
新建邀请
有效期至 %1$s
撤销
此邀请已失效
已屏蔽
取消屏蔽
验证联系人
请当面或通过电话，将此号码与 %1$s 手机上的号码进行比较。如果两者相同，说明没有人在中间冒充。
安全号码
改为扫描对方的代码
标记为已验证
取消验证
我们在一起
我是直接从对方手机上扫描此代码的。该联系人将标记为已验证。
自动（推荐）
应用会向 Tor Project 询问哪些网桥在您的国家可用，如果某种网桥无法连接，就换另一种。该请求看起来像访问一个普通网站。Tor Project 和传输它的网络能看到您的 IP 地址，但永远看不到您的消息。
自动查找网桥
Tor 无法连接
您所在地区可能封锁了 Tor。网桥可以绕过封锁。
正在尝试其他网桥，可能需要几分钟。您也可以自己选择网桥。
此网桥在您所在地区可能被封锁。请尝试自动网桥或其他类型。
请输入密码
解锁
密码错误
尝试次数过多。请在 %1$d 秒后重试。
锁定与隐私
已设密码
未设密码
应用密码
打开应用时以及在后台一段时间后会要求输入。没有它，您的资料、联系人、消息和文件都无法解密，即使拿到手机存储的副本也一样。如果忘记密码，一切都会丢失：任何人都无法找回。
设置密码
更改密码
移除密码
当前密码
新密码
密码必须与紧急 PIN 码不同
何时要求密码
应用关闭后立即
在后台 %1$d 分钟后
立即锁定
关闭应用并清除内存中的密钥。在再次输入密码之前，任何内容都无法读取，也不会收到消息。
紧急 PIN 码
输入此 PIN 码而不是密码，会立即清除应用中的一切：资料、联系人、消息和文件。之后应用看起来像刚安装的一样。此操作无法撤销，您的联系人也不会收到通知。
设置紧急 PIN 码
更改紧急 PIN 码
移除紧急 PIN 码
紧急 PIN 码
再次输入 PIN 码
PIN 码必须与密码不同
阻止截屏
同时在最近使用的应用列表中隐藏应用内容。
应用图标
应用在主屏幕上的样子。伪装期间，通知不显示姓名和文字。手机设置中仍会显示真实名称。
计算器
笔记
天气
打开查看新内容
正在后台运行
%1$s 的应用开始了新的安全会话。重新安装应用、换到另一部手机或从备份恢复后都会这样。如果 %1$s 没有做过这些，可能有其他人拿到了其密钥：请通过其他方式问一问。
确定
阅后即焚
此聊天中的新消息会在所选时间后从双方手机上消失：发出的消息从发送时起计时，收到的消息从查看后起计时。%1$s 会收到通知，也可以更改。但无法阻止任何人事先拍下消息。
关闭
%1$d 分钟
1 小时
1 天
1 周
消息在 %1$s 后消失
隐藏此聊天
此聊天会从列表中移除，其通知不显示名字或内容。要再次查看，请在“设置”“锁定与隐私”“隐藏的聊天”中输入同一代码。忘记的代码无法找回。
代码
再次输入代码
隐藏
重新在列表中显示此聊天
隐藏的聊天
输入代码以显示用它隐藏的聊天，直到你离开应用一分钟。应用从不提示代码是否正确。
显示
正在显示隐藏的聊天
再次隐藏
表情符号
键盘
分享应用
把应用给别人，无需联网也可以
无需联网
通过快速分享、蓝牙、聊天或手机提供的其他方式，发送本应用自己的安装文件（%1$s）。文件不经过我们，因此在网站被封锁的地方也能用。
发送安装文件
给接收者的说明
打开文件，并在 Android 询问时允许安装。只接受你信任的人发来的文件：被篡改的文件可能会监视你。如有可能，请将这些数字与网站下载页面或发送者手机上显示的数字对比。Android 会拒绝用其他证书签名的更新。
签名证书 SHA-256
安装文件 %1$s 的 SHA-256
正在计算…
联网时
对方扫描此二维码或打开链接，从网站下载应用。
链接
发送前会从视频中移除地点、设备、日期和其他隐藏信息。画面和声音不会改变。
未能移除隐藏信息
应用无法充分解析此视频，因而无法移除地点、设备和日期，视频中可能仍含有这些信息。只有在不会危及任何人时才发送。
按原样发送
密码错误多次后清除
连续输错这么多次密码后，应用中的一切都会被清除，与紧急 PIN 相同。锁屏界面不会提示这一点，手误输错也会计入。
输错 %1$d 次后
从不
转交你的网桥
在 Tor 被封锁的地方，对你有效的网桥也可能对朋友有效。只交给你信任的人：拿到网桥的人可以举报它们，使其被封锁。
Tor 通过网桥连接后，网桥会显示在这里。
网桥二维码
正在使用 %1$d 个网桥
发送给联系人
已发送给 %1$s
使用这些网桥
Tor 将用这些网桥代替你当前的选择重新启动。只有信任发送者时才使用：网桥能看到你在使用 Tor，但看不到你在做什么。
使用
扫描网桥二维码
新版本
开
版本 %1$s 已发布
当前是版本 %1$s。应用不会自动更新：新版本需要像第一次那样手动安装。
查找新版本
应用每天一次通过 Tor 向 GitHub 询问已发布的版本。GitHub 看到的是一个 Tor 用户，而不是你。不会下载任何内容。
尚未查找：正在等待 Tor。
上次查找：%1$s
从网站或 GitHub 下载，或向已有的人索取。安装前，请将文件和证书与这些数字对比。新版本会覆盖安装在当前版本上，并保留你的数据。
发布说明中给出的签名证书不同。不要安装这个版本：它可能不是我们发布的。无论如何，Android 也会拒绝将其作为更新安装。
下载页面
发布说明
在应用内拍照
拍照
切换摄像头
要发送的照片
遮挡人脸
正在查找人脸…
未找到人脸。侧脸或远处的人脸可能会被遗漏。
已遮挡人脸：%1$d。侧脸或远处的人脸可能会被遗漏。
在其他任何内容上拖动即可遮挡；点按方框可取消遮挡。照片将按你所见发送，不含隐藏信息，也不会保存到图库。
模糊
黑色
快速锁定
现在清除应用中的所有内容？此操作无法撤销。
清除
连接紧急应用？
%1$s 请求允许触发本应用设置中选择的紧急操作。其他应用只能让它关闭并锁定。
连接
紧急按钮
将“快速锁定”图块添加到快捷设置，或连接 Ripple 等紧急应用。两者都会立即执行以下操作，无需打开应用：
关闭并锁定
关闭、锁定并伪装成计算器（若尚未伪装）
清除所有内容（图块会先询问）
没有应用密码时，关闭不会锁定任何内容。
未连接紧急应用。紧急应用需在其自身设置中连接。
已连接的紧急应用：%1$s
断开连接
如果长时间未打开应用
如果你这么多天没有打开应用，它可以发送你现在写好的消息，并清除所有内容。前一天会有通知提醒你。打开掩护资料不计算在内。
从不
%1$d 天后
然后清除所有内容
在消息发送一天后；如果没有消息则立即清除。应用锁定时也能清除；只有在你的资料处于打开状态（无密码或已解锁）时消息才会发出。
要发送的消息
在应用联网后立即发送给你选择的联系人。
消息
还没有联系人。
移除消息
提醒
该再次打开应用了。
掩护资料
第二个独立的资料，有自己的名称、地址和联系人，用于你被迫打开应用的情况。输入掩护密码（而不是你的密码）即可打开它，其中不会出现这些关于密码和清除的设置。打开期间，你自己的资料收不到任何内容。了解本应用的人可能会猜到存在掩护资料。
设置掩护资料
重新创建
删除掩护资料
掩护密码
必须与你的密码和紧急 PIN 不同
设置应用密码后，伪装的应用会以可用的计算器、便签或天气应用打开。要进入聊天：在计算器中把密码作为数字输入并按 =（密码含字母时长按 =）；在便签中搜索它；在天气中长按城市名称，并把它作为城市输入。紧急 PIN 和掩护密码在那里同样有效。错误的代码不会显示任何内容。
错误
完成
删除
标题
便签
搜索便签
没有便签
未找到便签
新便签
晴
局部多云
多云
雨
阵雨
选择城市
离线 · 更新于 %1$s
城市
设置
请在上方设置应用密码，这样伪装的应用会以可用的计算器、便签或天气应用打开，而不是直接进入聊天。
语音消息
选择你的声音听起来如何。声音在发送前于本手机上改变；只发送改变后的声音。
原声
女声
男声
童声
低沉
机器人
让不认识你的人难以认出你。对专家无效：改变的音高可以部分还原，你的口音、说话方式和用词不会改变。机器人改变最多。
将发送你本人的声音。认识你声音或有你录音的人可以认出你。
录音
停止
录音中 %1$d:%2$02d
正在改变声音…
试听
重新录音
无法使用麦克风或无法改变声音。
播放
无法播放
回复
你
取消回复
在本手机上删除
为所有人删除
为所有人删除？
消息会在这里删除，并在能联系到对方时从对方手机上删除，连同文件。对方已经读过、复制或保存的内容仍归对方所有，被修改过的应用也可能忽略这个请求。
消息操作
个人笔记
仅供你自己使用。从不发送，加密保存在本手机上，只有在备份包含消息时才会被备份。
写笔记
添加笔记
表情
节省流量
照片最大 1024 像素，视频为 360p、每秒 15 帧，语音质量较低。使用移动数据时，不经询问不会下载任何内容。
连接检查
可能的阻碍
只根据 Android 和本应用已知的信息，检查通常阻碍消息的原因。检查时不发送任何内容。
本手机
没有网络
请打开 Wi-Fi 或移动数据。如果蓝牙已打开，附近的联系人仍可联系。
已连接到%1$s，但无法上网
Android 无法通过此网络访问互联网。可能是酒店、咖啡馆那样的登录页面，或者被封锁了。打开浏览器查看，或换一个网络。
通过%1$s上网
Android 的流量节省程序在后台阻止了本应用
这样消息只会在应用打开时到达。请在 Android 设置中允许 Onion Messenger 不受限制地使用数据。
电池优化可能会延迟消息
Android 可能让应用休眠，消息就会迟到。
时钟自动设置：%1$s
时钟手动设置：%1$s
如果日期或时间偏差超过约一小时，Tor 就无法连接。请检查日期、时间和时区，或设为自动。
Tor 已经尝试很久，这里可能被封锁了。请尝试网桥。
Tor 使用%1$s已尝试很久。请换一种网桥。
没有打开任何连接方式。
联系人
最近没有联系不上的联系人。
联系不上的联系人：%1$d
他们的手机可能已关机或离线。消息会等待，一旦能联系上就会发出。
流量
本应用自手机开机以来使用：%1$s
节省流量已开启：照片、视频和语音消息以更小的尺寸发送，使用移动数据时不经询问不下载任何内容。
节省流量已关闭。可在“流量与下载”中开启。
VPN
Wi-Fi
移动数据
安全指南
保护自己的建议
保护自己的简短建议。它们是应用的一部分，没有网络也能阅读。
它能保护什么，不能保护什么
Onion Messenger 让中间的网络看不到你写了什么、写给谁，而且没有可以交出这些内容的服务器。它无法防范已经装有间谍软件的手机、能看到你屏幕的人，或你的聊天对象——对方可以复制或拍下任何内容。这是一个未经独立审计的实验性测试版。
确认真的是对方
任何人都可以用任何名字。请当面比对你们的代码，或在能认出对方声音的通话中比对，然后把联系人标为已验证。如果应用提示已验证联系人的密钥变了，在写任何敏感内容之前，先用其他方式问问对方。
锁定应用
设置应用密码，并在应用一关闭就要求输入。输入紧急 PIN 代替密码会清除一切。图标可以伪装成计算器、笔记或天气；应用会真的这样运作，只有输入你的代码才会打开聊天。
如果手机可能被拿走
重要的聊天请使用阅后即焚消息，不再需要的内容请删除。把“快速锁定”磁贴加到快捷设置中，一触即可关闭应用。如果你可能被迫打开应用，用第二个密码可以打开只有无害联系人的掩护资料。如果你可能拿不回手机，请选择多日未打开应用后清除一切。
照片、视频和声音
发送前会从照片和大多数视频中移除地点、设备和日期，但画面内容仍可能暴露你：面孔、路牌、窗户、制服。请遮住不需要的部分。改变后的声音让陌生人难以认出你，但专家仍可能认出，而且你的用词和说话方式不会改变。
不被定位
Tor 和 I2P 不会透露你在哪里。直接连接会向联系人显示你的网络地址，默认关闭，只有你为某个人允许后才会使用：绝不要对不完全信任的人开启。Wi-Fi 和蓝牙会让附近的人看出有人在用本应用；只在需要时打开。
当互联网受审查时
如果 Tor 连不上，请在网桥设置中选择自动网桥或 Snowflake，并打开连接检查。没有互联网时，附近的联系人仍可通过 Wi-Fi 或蓝牙发消息，应用和可用的网桥也可以在手机之间传递。
安全地获取应用
只从官方网站、GitHub 或你信任的人那里安装，并比对“分享应用”中显示的证书指纹。来自其他地方的副本可能被改动过。请用强密码保护备份，并且不要把备份存在手机上。
你的手机
保持 Android 更新，使用屏幕锁，不要安装不需要的应用。能读取屏幕的应用，例如来路不明的输入法或无障碍工具，也能读取你的消息。
流量与下载
发送照片、视频和语音
普通
照片最大 1600 像素，视频为 480p，语音清晰。手机屏幕上看绰绰有余。
原始
照片和视频保持原样，只去掉隐藏信息。最耗流量。
将按上方选择的大小缩小后发送。
会先压缩视频，可能需要一分钟。期间请保持聊天打开。
发送原始文件
无法压缩视频
这部手机无法重新编码它。可以按原样发送，仍会去掉隐藏信息，但会用更多流量。
照片
视频
有声音
无声音
开始录制
停止录制
发送这段视频？
在应用内录制，从不保存到相册。发送前会去掉地点、设备和日期。
遮住视频中的人脸
正在查找人脸… %1$d%%
在 %2$d 个时刻中的 %1$d 个找到人脸。侧脸、背对或远处的人脸可能漏掉：请手动标出。
没有找到人脸。侧脸、背对或远处的人脸可能漏掉：请手动标出。
拖动滑块，查看任一时刻发送时的样子。拖画可在整段视频中遮住一个区域；点按框可取消。
除一个区域外全部模糊
拖画要保持清晰的区域。其余部分都会模糊，区域内的人脸仍会被遮住。
最小
图片最大 800 像素，视频为 240p、每秒 12 帧，语音为最低音质，适合缓慢、受封锁或昂贵的连接。使用移动数据时，不经询问不会下载任何内容。
约 %1$s
通话
通话需要麦克风。你可以在 Android 的应用设置中允许。
正在呼叫…
正在响铃…
来电
接听
拒绝
挂断
静音
扬声器
通过 %1$s
本地 Wi-Fi
互联网
通话已结束
已拒绝
忙线
无人接听
暂时无法联系
连接已断开
未接来电
通话
进行中的通话
通话中
在应用中查看来电者。
声音：%1$s
呼出通话
已取消
对方看到的画面
正在寻找人脸…
不开摄像头，对方只能听到你的声音。
打开摄像头
关闭摄像头
切换摄像头
人脸：%1$s
除中间外全部模糊
侧脸或远处的人脸可能会漏掉。角落里的画面正是发送出去的内容。
不遮挡
添加文件或图片
摄像头
切换'''
T['ko']='''뒤로
데이터를 열 수 없습니다
이 기기의 암호화된 저장소를 읽을 수 없습니다. 삭제되거나 덮어쓴 내용은 없습니다.
Onion Messenger에 오신 것을 환영합니다
메시지는 기기 간에 직접 전달됩니다. 계정도 서버도 없습니다. 연락처에 표시될 이름을 정하세요.
독립적인 보안 감사를 받지 않은 실험적 베타 버전입니다. 비밀 유지에 안전이 달려 있다면 이 앱에 의존하지 마세요.
내 이름
프로필 만들기
Wi-Fi
블루투스
직접 IP
꺼짐
연결 중: %1$d%%
네트워크 없음
켜짐
블루투스를 켜고 접근을 허용하세요
이 기기에서 지원되지 않음
오류: %1$s
오프라인 상태입니다
연결
연결 끊기
설정에서 모든 연결이 꺼져 있습니다
설정
아직 연락처가 없습니다
내 코드를 공유하거나 다른 사람의 코드를 추가하세요. 요청이 수락되면 메시지를 주고받을 수 있습니다.
내 코드
연락처 추가
아직 메시지가 없습니다
나: %1$s
상대방이 이 코드를 스캔하게 하거나 서로 신뢰하는 방법으로 보내세요.
아직 주소가 없습니다. Tor나 I2P에 처음 연결될 때까지 이 코드는 가까운 곳에서 Wi-Fi나 블루투스로만 사용할 수 있습니다.
내 연락처 코드가 담긴 QR 코드
내 주소
키 지문
복사
공유
Onion Messenger 연락처 코드
내 IP 주소 포함
이 코드를 보는 사람은 누구나 내 IP 주소를 알게 됩니다.
QR 코드 스캔
카메라로 상대방의 코드를 비추세요
연락처 코드
올바른 연락처 코드가 아닙니다
내 코드입니다
이 연락처는 이 버전에서 지원하지 않는 연결만 사용합니다
상대방의 화면에서 직접 받은 코드가 아니라면 함께 지문을 비교하세요.
메시지
보내기
대기 중
전달됨
%1$s님에게 인사해 보세요
지금은 %1$s님에게 연결할 수 없습니다. 대기 중인 메시지는 자동으로 전송됩니다.
%1$s님이 메시지를 수락하지 않았습니다. 상대방이 내 코드를 추가했나요?
이 주소에서 찾은 키는 %1$s님의 것이 아닙니다. 아무것도 보내지 않았습니다. 새 코드를 요청하세요.
메시지가 너무 깁니다
연락처 정보
주소
알려진 주소 없음
직접 연결 허용
Tor보다 빠르지만 나와 %1$s님이 서로의 IP 주소를 보게 됩니다. 두 사람 모두 허용해야 합니다.
연결
내 위치와 대화 상대를 숨깁니다. 권장합니다.
인터넷 없이도 같은 네트워크에 있는 연락처를 찾습니다. 네트워크의 다른 사람이 내가 이 앱을 쓴다는 것을 볼 수 있습니다.
인터넷 없이도 몇 미터 안의 연락처를 찾습니다. 주변 사람이 누군가 이 앱을 쓴다는 것을 볼 수 있습니다.
Tor 없이 인터넷으로, 내가 허용한 연락처와만 연결합니다. 상대방과 통신 사업자가 내 IP 주소를 볼 수 있습니다.
포트
공인 주소(선택 사항)
공유기가 포트 %1$s을(를) 이 기기로 전달하는 경우 입력하세요.
저장
Tor 브리지
Tor가 차단된 곳에서는 브리지를 사용하세요.
브리지 없음
내장 obfs4
내장 Snowflake
내 브리지
브리지, 한 줄에 하나씩
bridges.torproject.org 또는 텔레그램의 @GetBridgesBot에서 받을 수 있습니다.
올바른 브리지가 아닙니다
언어
시스템 기본값
Onion Messenger 실행 중
연락처가 나에게 연결할 수 있습니다
연결
연락처가 나에게 연결할 수 있는 동안 표시됩니다
채팅
프로필
사진, 키 및 백업
사진 선택
제거
연락처가 이 사진을 볼 수 있습니다. 암호화되어 전송됩니다.
연락처가 이 이름을 볼 수 있습니다. 암호화되어 전송됩니다.
백그라운드 실행
메시지는 상대방의 휴대전화에서 직접 오므로 이 앱은 항상 연결 가능한 상태여야 합니다. Android가 배터리를 아끼려고 앱을 절전 상태로 전환하면 메시지가 늦게 오거나 오지 않을 수 있습니다. 계속 실행하면 배터리를 조금 더 사용합니다.
앱이 계속 실행될 수 있습니다
Android가 앱을 절전 상태로 전환할 수 있습니다
계속 실행 허용
삼성 휴대전화의 경우
삼성은 자체 규칙에 따라서도 앱을 절전 상태로 전환합니다. 배터리 설정에서 백그라운드 사용 제한을 열고 Onion Messenger를 절전하지 않는 앱에 추가하세요.
배터리 설정 열기
계속
백업
프로필 내보내기 또는 가져오기
프로필 내보내기
키, 이름, 사진, 연락처, 설정, Tor 및 I2P 주소를 암호화된 파일 하나에 저장합니다. 파일과 비밀번호를 가진 사람은 누구나 내용을 읽고 나를 사칭할 수 있습니다.
프로필 가져오기
‘프로필 내보내기’로 만든 파일을 엽니다. 이 기기의 프로필을 대체합니다.
파일 선택
비밀번호
%1$s자 이상이어야 합니다. 잊어버리면 복구할 수 없습니다.
비밀번호 다시 입력
비밀번호가 일치하지 않습니다
메시지 포함
끄면 프로필과 연락처만 저장합니다. 파일은 포함되지 않습니다.
프로필을 내보냈습니다
비밀번호가 틀렸거나 파일이 손상되었습니다
사용할 수 있는 Onion Messenger 백업이 아닙니다
파일을 읽거나 저장할 수 없습니다
프로필은 한 번에 한 기기에서만 사용하세요. 두 기기가 온라인이면 메시지는 그중 하나에만 도착합니다.
이 프로필을 대체할까요?
내보내지 않았다면 이 기기의 현재 프로필, 연락처, 메시지가 사라집니다.
대체
취소
Tor처럼 누구와 대화하는지 숨깁니다. 연결에 몇 분이 걸릴 수 있고 배터리를 더 씁니다. Tor가 안 될 때 두 번째 경로로 유용합니다.
알림에 이름과 메시지 표시
끄면 메시지가 왔다는 것만 알립니다. 켜면 다른 앱이나 알림 기록에서 내용을 읽을 수 있습니다.
새 메시지
메시지
이름 바꾸기
이 이름은 나에게만 보입니다. 비워 두면 다시 “%1$s”(으)로 표시됩니다.
이름
상대가 정한 이름: %1$s
연락처 삭제
%1$s 님을 삭제할까요?
이 연락처와 주고받은 모든 메시지가 이 기기에서 삭제되며 되돌릴 수 없습니다. 상대에게는 알리지 않습니다. 다시 메시지를 보내려면 상대가 새 요청을 보내야 합니다.
이 기기에 %1$s 님의 파일을 받을 여유 공간이 부족합니다.
파일 보내기
이 파일을 보낼까요?
보내기 전에 사진에서 장소, 시간, 기기 등 숨은 정보를 제거합니다.
파일은 있는 그대로 전송됩니다. 문서와 동영상에는 이름이나 장소 같은 숨은 정보가 들어 있을 수 있습니다.
파일 준비 중…
파일은 최대 %1$s까지 가능합니다
아직 다운로드되지 않음
%1$s / %2$s
더 이상 사용할 수 없음
다운로드
열기
사본 저장
여기서는 파일이 암호화되어 있습니다. 저장한 사본은 암호화되지 않으며, 파일을 여는 앱이 파일을 보관할 수도 있습니다.
파일 삭제
%1$s 님이 보낸 파일입니다. 기다리던 파일일 때만 여세요. 믿는 사람이 보낸 파일도 해로울 수 있습니다.
이 기기에는 이 파일을 열 수 있는 앱이 없습니다
자동 다운로드
더 큰 파일은 ‘다운로드’를 누를 때까지 기다립니다.
안 함
최대 %1$s
연락처 요청
내 코드를 가진 사람은 추가를 요청할 수 있습니다. 수락하기 전까지 상대방은 아무것도 알 수 없습니다.
요청 없음
내 코드를 가진 모든 사람의 요청 허용
끄면 초대를 받은 사람만 요청할 수 있습니다.
새 연락처 요청
수락
거절
모두 거절
차단
이미 %1$s(이)라는 연락처가 있습니다. 이 요청은 다른 키를 사용하므로 다른 사람일 수 있습니다.
요청을 보내는 중입니다. %1$s님에게 보내는 메시지는 요청이 수락될 때까지 기다립니다.
요청과 함께 보낼 메시지(선택 사항)
초대됨
확인되지 않음
확인됨
확인되지 않은 연락처의 파일과 사진은 요청하지 않는 한 다운로드되거나 표시되지 않습니다.
주의: %1$s님에 대해 다른 키가 나타났습니다. 신뢰하기 전에 이 연락처를 다시 확인하세요.
초대
24시간 안에 한 번의 요청에만 쓸 수 있는 코드입니다. 수락 여부는 여전히 직접 결정합니다.
새 초대
%1$s까지 유효
취소하기
이 초대는 더 이상 유효하지 않습니다
차단됨
차단 해제
연락처 확인
직접 만나거나 통화하면서 이 번호를 %1$s님의 휴대전화에 표시된 번호와 비교하세요. 두 번호가 같으면 중간에 끼어든 사람이 없는 것입니다.
안전 번호
대신 상대방의 코드 스캔
확인됨으로 표시
확인 표시 제거
함께 있습니다
상대방의 휴대전화에서 직접 이 코드를 스캔했습니다. 연락처가 확인됨으로 표시됩니다.
자동(권장)
앱이 Tor Project에 내 국가에서 작동하는 브리지를 묻고, 연결되지 않으면 다른 종류를 시도합니다. 이 요청은 일반 웹사이트 방문처럼 보입니다. Tor Project와 요청을 전달하는 네트워크는 IP 주소를 볼 수 있지만 메시지는 절대 볼 수 없습니다.
브리지 자동으로 찾기
Tor에 연결할 수 없습니다
이곳에서 Tor가 차단되었을 수 있습니다. 브리지로 차단을 우회할 수 있습니다.
다른 브리지를 시도하는 중입니다. 몇 분 걸릴 수 있습니다. 브리지를 직접 선택할 수도 있습니다.
이곳에서 이 브리지가 차단되었을 수 있습니다. 자동 브리지나 다른 종류를 시도하세요.
비밀번호를 입력하세요
잠금 해제
비밀번호가 틀렸습니다
시도 횟수가 너무 많습니다. %1$d초 후에 다시 시도하세요.
잠금 및 개인정보
비밀번호 사용 중
비밀번호 없음
앱 비밀번호
앱을 열 때와 백그라운드에서 일정 시간이 지난 뒤 묻습니다. 비밀번호가 없으면 휴대폰 저장소를 복사하더라도 프로필, 연락처, 메시지, 파일을 복호화할 수 없습니다. 잊어버리면 모든 것을 잃습니다. 누구도 복구할 수 없습니다.
비밀번호 설정
비밀번호 변경
비밀번호 제거
현재 비밀번호
새 비밀번호
비밀번호는 긴급 PIN과 달라야 합니다
비밀번호 요청 시점
앱을 닫자마자
백그라운드에서 %1$d분 후
지금 잠그기
앱을 닫고 키를 잊습니다. 비밀번호를 다시 입력할 때까지 아무것도 읽을 수 없고 메시지도 도착하지 않습니다.
긴급 PIN
비밀번호 대신 이 PIN을 입력하면 앱의 모든 것, 즉 프로필, 연락처, 메시지, 파일이 즉시 지워집니다. 그 후 앱은 새로 설치한 것처럼 보입니다. 되돌릴 수 없으며 연락처에는 알림이 가지 않습니다.
긴급 PIN 설정
긴급 PIN 변경
긴급 PIN 제거
긴급 PIN
PIN 다시 입력
PIN은 비밀번호와 달라야 합니다
스크린샷 차단
최근 앱 목록에서도 앱 내용을 숨깁니다.
앱 아이콘
홈 화면에 앱이 표시되는 모습입니다. 위장 중에는 알림에 이름이나 내용이 표시되지 않습니다. 휴대폰 설정에는 여전히 실제 이름이 표시됩니다.
계산기
메모
날씨
새 소식을 보려면 여세요
백그라운드에서 실행 중
%1$s의 앱이 새 보안 세션을 시작했습니다. 앱을 다시 설치하거나 다른 휴대폰으로 옮기거나 백업에서 복원하면 이렇게 됩니다. %1$s이(가) 이 중 아무것도 하지 않았다면 다른 사람이 키를 가지고 있을 수 있습니다. 다른 방법으로 물어보세요.
확인
사라지는 메시지
이 채팅의 새 메시지는 선택한 시간이 지나면 두 휴대폰에서 모두 사라집니다. 보낸 메시지는 보낸 때부터, 받은 메시지는 본 뒤부터 계산합니다. %1$s에게도 알려지며 상대도 바꿀 수 있습니다. 누군가 미리 메시지를 촬영하는 것은 막을 수 없습니다.
끄기
%1$d분
1시간
1일
1주
메시지가 %1$s 후 사라집니다
이 채팅 숨기기
채팅이 목록에서 빠지고, 알림에 이름이나 내용이 표시되지 않습니다. 다시 보려면 설정, 잠금 및 개인정보, 숨긴 채팅에 같은 코드를 입력하세요. 잊은 코드는 복구할 수 없습니다.
코드
코드 다시 입력
숨기기
이 채팅을 목록에 다시 표시
숨긴 채팅
코드를 입력하면 그 코드로 숨긴 채팅이 앱을 1분 동안 떠날 때까지 표시됩니다. 앱은 코드가 맞는지 절대 알려 주지 않습니다.
표시
숨긴 채팅 표시 중
다시 숨기기
이모지
키보드
앱 공유
인터넷 없이도 다른 사람에게 주기
인터넷 없이
이 앱의 설치 파일(%1$s)을 Quick Share, 블루투스, 채팅 등 휴대폰이 제공하는 방법으로 보냅니다. 저희를 거치지 않으므로 웹사이트가 차단된 곳에서도 됩니다.
설치 파일 보내기
받는 사람에게
파일을 열고 Android가 물으면 설치를 허용하세요. 신뢰하는 사람에게서만 받으세요. 변조된 파일은 당신을 감시할 수 있습니다. 가능하면 이 숫자를 웹사이트 다운로드 페이지나 보낸 사람의 휴대폰에 표시된 숫자와 비교하세요. Android는 다른 인증서로 서명된 업데이트를 거부합니다.
서명 인증서 SHA-256
설치 파일 %1$s SHA-256
계산 중…
인터넷이 있을 때
상대가 이 코드를 스캔하거나 링크를 열어 웹사이트에서 앱을 내려받습니다.
링크
보내기 전에 동영상에서 장소, 기기, 날짜 및 기타 숨겨진 정보를 제거합니다. 화면과 소리는 바뀌지 않습니다.
숨겨진 정보를 제거하지 못함
앱이 이 동영상을 충분히 해석하지 못해 장소, 기기, 날짜를 제거할 수 없었습니다. 이 정보가 남아 있을 수 있습니다. 누구도 위험해지지 않을 때만 보내세요.
그대로 보내기
비밀번호를 여러 번 틀리면 삭제
이 횟수만큼 연속으로 비밀번호를 틀리면 긴급 PIN처럼 앱의 모든 것이 삭제됩니다. 잠금 화면은 이를 알려 주지 않으며, 실수로 잘못 누른 것도 셉니다.
%1$d번 틀리면
안 함
브리지 전달하기
Tor가 차단된 곳에서는 나에게 되는 브리지가 친구에게도 될 수 있습니다. 신뢰하는 사람에게만 주세요. 가진 사람은 브리지를 신고해 차단되게 할 수 있습니다.
Tor가 브리지로 연결되면 여기에 표시됩니다.
브리지 QR 코드
사용 중인 브리지 %1$d개
연락처에 보내기
%1$s님에게 보냄
이 브리지 사용
Tor가 현재 선택 대신 이 브리지로 다시 시작합니다. 보낸 사람을 신뢰할 때만 사용하세요. 브리지는 Tor를 쓴다는 것은 보지만 무엇을 하는지는 보지 못합니다.
사용
브리지 QR 코드 스캔
새 버전
켬
버전 %1$s 사용 가능
현재 버전은 %1$s입니다. 앱은 스스로 업데이트하지 않습니다. 새 버전은 처음처럼 직접 설치합니다.
새 버전 찾기
하루에 한 번 앱이 Tor를 통해 GitHub에 어떤 버전이 나왔는지 묻습니다. GitHub는 당신이 아닌 Tor 사용자를 봅니다. 아무것도 내려받지 않습니다.
아직 찾지 않음: Tor를 기다리는 중.
마지막 확인 %1$s
웹사이트나 GitHub에서 내려받거나, 가진 사람에게 부탁하세요. 설치 전에 파일과 인증서를 이 숫자와 비교하세요. 이 버전 위에 설치되며 데이터는 유지됩니다.
릴리스 노트에 다른 서명 인증서가 적혀 있습니다. 이 버전을 설치하지 마세요. 저희가 만든 것이 아닐 수 있습니다. 어차피 Android도 업데이트로 받아들이지 않습니다.
다운로드 페이지
릴리스 노트
앱에서 사진 찍기
사진 찍기
카메라 전환
보낼 사진
얼굴 가리기
얼굴을 찾는 중…
얼굴을 찾지 못했습니다. 옆모습이나 멀리 있는 얼굴은 놓칠 수 있습니다.
가린 얼굴: %1$d. 옆모습이나 멀리 있는 얼굴은 놓칠 수 있습니다.
다른 부분을 드래그하면 가려지고, 테두리를 탭하면 가림이 해제됩니다. 사진은 보이는 그대로 숨은 정보 없이 전송되며 갤러리에 저장되지 않습니다.
흐림
검정
빠른 잠금
지금 앱의 모든 내용을 지울까요? 되돌릴 수 없습니다.
지우기
긴급 앱을 연결할까요?
%1$s에서 이 앱 설정에서 선택한 긴급 동작을 실행할 수 있도록 허용을 요청합니다. 다른 앱은 앱을 닫고 잠그는 것만 할 수 있습니다.
연결
긴급 버튼
빠른 설정에 ‘빠른 잠금’ 타일을 추가하거나 Ripple 같은 긴급 앱을 연결하세요. 어느 쪽이든 앱을 열지 않고 즉시 다음을 실행합니다.
닫고 잠그기
닫고 잠근 뒤 계산기로 위장(아직 위장하지 않은 경우)
모두 지우기(타일은 먼저 확인)
앱 비밀번호가 없으면 닫아도 아무것도 잠기지 않습니다.
연결된 긴급 앱이 없습니다. 긴급 앱은 그 앱의 설정에서 연결합니다.
연결된 긴급 앱: %1$s
연결 해제
앱을 열지 않으면
이 기간 동안 앱을 열지 않으면 지금 작성한 메시지를 보내고 모든 내용을 지울 수 있습니다. 하루 전에 알림으로 알려 드립니다. 위장 프로필을 여는 것은 포함되지 않습니다.
안 함
%1$d일 후
그다음 모두 지우기
메시지를 보내고 하루 뒤, 메시지가 없으면 즉시. 앱이 잠겨 있어도 지울 수 있지만, 메시지는 내 프로필이 열려 있을 때(비밀번호 없음 또는 잠금 해제)만 전송됩니다.
보낼 메시지
앱이 온라인이 되는 즉시 선택한 연락처로 보냅니다.
메시지
아직 연락처가 없습니다.
메시지 삭제
알림
앱을 다시 열 때가 되었습니다.
위장 프로필
앱을 억지로 열어야 할 때를 위한, 이름·주소·연락처가 따로 있는 두 번째 프로필입니다. 내 비밀번호 대신 위장 비밀번호를 입력하면 열리며, 그 안에는 비밀번호와 삭제에 관한 이 설정이 나타나지 않습니다. 열려 있는 동안 내 프로필로는 아무것도 도착하지 않습니다. 이 앱을 아는 사람은 위장 프로필이 있다고 짐작할 수 있습니다.
위장 프로필 만들기
새로 만들기
위장 프로필 삭제
위장 비밀번호
내 비밀번호 및 긴급 PIN과 달라야 합니다
앱 비밀번호가 있으면 위장한 앱이 실제로 작동하는 계산기, 메모, 날씨 앱으로 열립니다. 채팅으로 가려면: 계산기에서는 비밀번호를 숫자로 입력하고 =를 누르세요(문자가 있는 비밀번호는 =를 길게 누름). 메모에서는 비밀번호를 검색하고, 날씨에서는 도시 이름을 길게 눌러 도시로 입력하세요. 긴급 PIN과 위장 비밀번호도 그곳에서 작동합니다. 잘못된 코드는 아무것도 보여 주지 않습니다.
오류
완료
삭제
제목
메모
메모 검색
메모 없음
메모를 찾을 수 없음
새 메모
맑음
구름 조금
흐림
비
소나기
도시 선택
오프라인 · %1$s 업데이트
도시
설정
위에서 앱 비밀번호를 설정하면 위장한 앱이 채팅 대신 실제로 작동하는 계산기, 메모, 날씨 앱으로 열립니다.
음성 메시지
목소리가 어떻게 들릴지 고르세요. 보내기 전에 이 휴대폰에서 바뀌며, 바뀐 목소리만 전송됩니다.
내 목소리
여성
남성
어린이
낮은 목소리
로봇
당신을 모르는 사람이 알아보기 어렵게 합니다. 전문가에게는 통하지 않습니다. 바뀐 음높이는 일부 되돌릴 수 있고, 억양과 말투와 단어는 그대로 남습니다. 로봇이 가장 많이 바꿉니다.
당신의 실제 목소리가 전송됩니다. 목소리를 알거나 녹음을 가진 사람은 당신을 알아볼 수 있습니다.
녹음
정지
녹음 중 %1$d:%2$02d
목소리를 바꾸는 중…
들어보기
다시 녹음
마이크를 사용할 수 없거나 목소리를 바꿀 수 없습니다.
재생
재생할 수 없음
답장
나
답장 안 함
이 휴대폰에서 삭제
모두에게서 삭제
모두에게서 삭제할까요?
메시지가 여기에서 삭제되고, 상대에게 연결되는 즉시 상대 휴대폰에서도 파일과 함께 삭제됩니다. 상대가 이미 읽거나 복사하거나 저장한 것은 남으며, 변경된 앱은 이 요청을 무시할 수 있습니다.
메시지 작업
개인 메모
나만 봅니다. 전송되지 않고 이 휴대폰에 암호화되어 저장되며, 메시지를 포함한 백업에만 들어갑니다.
메모 쓰기
메모 추가
이모지
데이터 절약
사진은 최대 1024픽셀, 동영상은 360p 초당 15프레임, 음성은 낮은 품질로 보냅니다. 모바일 데이터에서는 묻지 않고 아무것도 내려받지 않습니다.
연결 점검
방해가 될 수 있는 것
Android와 앱이 이미 알고 있는 정보만으로 메시지를 막는 흔한 원인을 살펴봅니다. 점검하려고 아무것도 보내지 않습니다.
이 휴대폰
네트워크 없음
Wi-Fi나 모바일 데이터를 켜세요. 블루투스가 켜져 있으면 가까운 연락처와는 계속 연결됩니다.
%1$s에 연결됐지만 인터넷이 안 됨
Android가 이 네트워크에서 인터넷에 접속하지 못했습니다. 호텔이나 카페처럼 로그인 페이지가 있거나 차단되었을 수 있습니다. 브라우저를 열어 확인하거나 다른 네트워크를 써 보세요.
%1$s로 인터넷 사용 중
Android 데이터 절약 모드가 백그라운드에서 앱을 막고 있음
그러면 앱이 열려 있을 때만 메시지가 도착합니다. Android 설정에서 Onion Messenger의 데이터 사용을 제한 없음으로 허용하세요.
배터리 최적화로 메시지가 늦어질 수 있음
Android가 앱을 잠재울 수 있고, 그러면 메시지가 늦게 도착합니다.
시계 자동 설정: %1$s
시계 수동 설정: %1$s
날짜나 시간이 한 시간 이상 틀리면 Tor가 연결할 수 없습니다. 시간대와 함께 확인하거나 자동으로 설정하세요.
Tor가 오래 시도하고 있어 이곳에서 차단되었을 수 있습니다. 브리지를 써 보세요.
Tor가 %1$s(으)로 오래 시도하고 있습니다. 다른 종류의 브리지를 써 보세요.
켜진 연결이 없습니다.
연락처
최근 연결되지 않은 연락처가 없습니다.
연결되지 않는 연락처: %1$d
상대 휴대폰이 꺼져 있거나 오프라인일 수 있습니다. 메시지는 기다렸다가 연결되는 즉시 전송됩니다.
데이터
휴대폰을 켠 뒤 앱이 사용한 데이터: %1$s
데이터 절약이 켜져 있습니다. 사진, 동영상, 음성 메시지를 더 작게 보내고, 모바일 데이터에서는 묻지 않고 아무것도 내려받지 않습니다.
데이터 절약이 꺼져 있습니다. 데이터 및 다운로드에서 켤 수 있습니다.
VPN
Wi-Fi
모바일 데이터
안전 안내
안전을 지키기 위한 조언
안전을 지키기 위한 짧은 조언입니다. 앱에 들어 있어 인터넷 없이도 읽을 수 있습니다.
지켜 주는 것과 지켜 주지 못하는 것
Onion Messenger는 무엇을 누구에게 쓰는지 중간의 네트워크로부터 숨기며, 이를 넘겨줄 수 있는 서버가 없습니다. 이미 스파이웨어가 깔린 휴대폰, 화면을 보는 사람, 그리고 무엇이든 복사하거나 촬영할 수 있는 대화 상대로부터는 지켜 주지 못합니다. 아무도 독립적으로 감사하지 않은 실험적 베타입니다.
정말 그 사람인지 확인하기
누구나 아무 이름이나 쓸 수 있습니다. 직접 만나거나 목소리를 알아볼 수 있는 통화에서 코드를 비교하고, 연락처를 확인됨으로 표시하세요. 확인된 연락처의 키가 바뀌었다고 앱이 경고하면, 민감한 내용을 쓰기 전에 다른 방법으로 물어보세요.
앱 잠그기
앱 비밀번호를 정하고 앱을 닫자마자 묻도록 하세요. 비밀번호 대신 긴급 PIN을 입력하면 모든 것이 지워집니다. 아이콘을 계산기, 메모, 날씨처럼 보이게 할 수 있으며, 그러면 앱이 실제로 그렇게 작동하고 당신의 코드로만 채팅이 열립니다.
휴대폰을 빼앗길 수 있다면
중요한 채팅에는 사라지는 메시지를 쓰고, 필요 없는 것은 지우세요. 빠른 설정에 빠른 잠금 타일을 추가하면 한 번에 앱을 닫을 수 있습니다. 앱을 열도록 강요받을 수 있다면, 두 번째 비밀번호로 무해한 연락처만 있는 위장 프로필이 열립니다. 휴대폰을 돌려받지 못할 수도 있다면, 며칠 동안 앱을 열지 않으면 지우기를 선택하세요.
사진, 동영상, 목소리
보내기 전에 사진과 대부분의 동영상에서 장소, 기기, 날짜를 지우지만, 화면에 보이는 것이 여전히 당신을 드러낼 수 있습니다. 얼굴, 도로 표지판, 창문, 제복 같은 것입니다. 필요 없는 부분은 가리세요. 바꾼 목소리는 낯선 사람이 알아보기 어렵게 하지만 전문가는 다르며, 말과 말투는 그대로 남습니다.
위치를 들키지 않기
Tor와 I2P는 당신이 어디 있는지 드러내지 않습니다. 직접 연결은 상대에게 인터넷 주소를 보여 주며, 한 사람에게 허용하기 전까지 꺼져 있습니다. 완전히 믿지 못하는 사람에게는 절대 허용하지 마세요. Wi-Fi와 블루투스는 근처 사람들에게 누군가 앱을 쓴다는 것을 보여 주므로 필요할 때만 켜세요.
인터넷이 검열될 때
Tor가 연결되지 않으면 브리지 설정에서 자동 브리지나 Snowflake를 고르고 연결 점검을 열어 보세요. 인터넷이 없어도 가까운 연락처는 Wi-Fi나 블루투스로 메시지를 보낼 수 있고, 앱과 작동하는 브리지를 휴대폰끼리 전할 수 있습니다.
앱을 안전하게 받기
공식 웹사이트, GitHub, 또는 믿을 수 있는 사람에게서만 설치하고, 앱 공유에 표시된 인증서 지문을 비교하세요. 다른 곳에서 받은 사본은 변조되었을 수 있습니다. 백업은 강한 비밀번호로 보호하고 휴대폰 자체에는 두지 마세요.
당신의 휴대폰
Android를 최신으로 유지하고 화면 잠금을 쓰며 필요 없는 앱은 설치하지 마세요. 알 수 없는 제조사의 키보드나 접근성 도구처럼 화면을 읽을 수 있는 앱은 메시지도 읽을 수 있습니다.
데이터 및 다운로드
사진, 동영상, 음성 보내기
보통
사진은 최대 1600픽셀, 동영상은 480p, 음성은 선명하게. 휴대폰 화면에는 충분합니다.
원본
사진과 동영상을 그대로, 숨겨진 정보만 빼고 보냅니다. 데이터를 가장 많이 씁니다.
위에서 고른 크기로 줄여서 보냅니다.
먼저 크기를 줄이며, 1분 정도 걸릴 수 있습니다. 그동안 채팅을 열어 두세요.
원본 보내기
동영상 크기를 줄이지 못했습니다
이 휴대폰에서 다시 인코딩하지 못했습니다. 숨겨진 정보는 여전히 빼고 그대로 보낼 수 있지만, 데이터를 더 씁니다.
사진
동영상
소리 켬
소리 끔
녹화 시작
녹화 중지
이 동영상을 보낼까요?
앱에서 녹화되며 갤러리에 저장되지 않습니다. 보내기 전에 장소, 기기, 날짜를 지웁니다.
동영상 속 얼굴 가리기
얼굴 찾는 중… %1$d%%
%2$d개 순간 중 %1$d개에서 얼굴을 찾았습니다. 옆얼굴, 돌린 얼굴, 먼 얼굴은 놓칠 수 있으니 직접 표시하세요.
얼굴을 찾지 못했습니다. 옆얼굴, 돌린 얼굴, 먼 얼굴은 놓칠 수 있으니 직접 표시하세요.
슬라이더로 보낼 모습 그대로 아무 순간이나 확인하세요. 드래그하면 동영상 전체에서 그 영역을 가리고, 테두리를 탭하면 해제합니다.
한 영역만 빼고 모두 흐리게
선명하게 둘 영역을 드래그하세요. 나머지는 모두 흐려지고, 그 안의 얼굴은 계속 가려집니다.
가장 작게
사진은 최대 800픽셀, 동영상은 240p에 초당 12프레임, 음성은 가장 낮은 음질로 보냅니다. 느리거나 차단되었거나 비싼 연결에 알맞습니다. 모바일 데이터에서는 묻지 않고 아무것도 내려받지 않습니다.
약 %1$s
전화
통화에는 마이크가 필요합니다. Android 앱 설정에서 허용할 수 있습니다.
거는 중…
신호 가는 중…
수신 전화
받기
거절
끊기
음소거
스피커
%1$s 경유
로컬 Wi-Fi
인터넷
통화 종료
거절됨
통화 중
응답 없음
지금은 연결할 수 없음
연결 끊김
부재중 전화
통화
진행 중인 통화
통화 중
누가 전화했는지는 앱에서 볼 수 있습니다.
목소리: %1$s
발신 통화
취소됨
상대방이 보는 화면
얼굴을 찾는 중…
카메라를 켜지 않으면 상대방은 목소리만 듣습니다.
카메라 켜기
카메라 끄기
카메라 전환
얼굴: %1$s
가운데 말고 모두 흐리게
옆을 보거나 멀리 있는 얼굴은 놓칠 수 있습니다. 모서리의 화면이 그대로 전송됩니다.
가리지 않음
파일 또는 사진 추가
카메라
전환'''
T['ja']='''戻る
データを開けません
この端末の暗号化ストレージを読み取れませんでした。削除や上書きは行われていません。
Onion Messenger へようこそ
メッセージは端末間で直接送られます。アカウントもサーバーもありません。連絡先に表示される名前を決めてください。
これは独立した監査を受けていない実験的なベータ版です。秘密の保持に安全がかかっている場合は、頼らないでください。
あなたの名前
プロフィールを作成
Wi-Fi
Bluetooth
直接 IP
オフ
接続中: %1$d%%
ネットワークなし
オン
Bluetooth をオンにしてアクセスを許可してください
この端末では利用できません
エラー: %1$s
オフラインです
接続
切断
設定ですべての接続がオフになっています
設定
連絡先はまだありません
自分のコードを共有するか、相手のコードを追加してください。リクエストが承認されるとメッセージをやり取りできます。
自分のコード
連絡先を追加
メッセージはまだありません
自分: %1$s
相手にこのコードを読み取ってもらうか、双方が信頼できる方法で送ってください。
まだアドレスがありません。Tor か I2P に初めて接続するまで、このコードは近くで Wi-Fi か Bluetooth を使う場合のみ有効です。
自分の連絡先コードの QR コード
自分のアドレス
鍵のフィンガープリント
コピー
共有
Onion Messenger の連絡先コード
自分の IP アドレスを含める
このコードを見た人は誰でもあなたの IP アドレスを知ることになります。
QR コードをスキャン
相手のコードにカメラを向けてください
連絡先コード
有効な連絡先コードではありません
これは自分のコードです
この連絡先は、このバージョンが対応していない接続のみを使用しています
相手の画面から直接読み取ったコードでない場合は、フィンガープリントを相手と照合してください。
メッセージ
送信
待機中
配信済み
%1$s さんに挨拶しましょう
現在 %1$s さんに接続できません。待機中のメッセージは自動的に送信されます。
%1$s さんはメッセージを受け入れていません。相手はあなたのコードを追加しましたか？
このアドレスで見つかった鍵は %1$s さんのものではありません。何も送信していません。新しいコードを依頼してください。
メッセージが長すぎます
連絡先の詳細
アドレス
不明
直接接続を許可
Tor より高速ですが、あなたと %1$s さんは互いの IP アドレスを知ることになります。双方の許可が必要です。
接続
あなたの居場所と会話の相手を隠します。推奨。
インターネットがなくても同じネットワーク上の連絡先を見つけます。ネットワーク上の他の人には、あなたがこのアプリを使っていることがわかります。
インターネットがなくても数メートル以内の連絡先を見つけます。近くの人には、誰かがこのアプリを使っていることがわかります。
Tor を使わずインターネットで、許可した連絡先とのみ接続します。相手と通信事業者にあなたの IP アドレスが見えます。
ポート
公開アドレス（任意）
ルーターがポート %1$s をこの端末に転送している場合に入力してください。
保存
Tor ブリッジ
Tor がブロックされている場所ではブリッジを使ってください。
ブリッジなし
内蔵 obfs4
内蔵 Snowflake
自分のブリッジ
ブリッジ（1 行に 1 つ）
bridges.torproject.org または Telegram の @GetBridgesBot で入手できます。
有効なブリッジではありません
言語
システムのデフォルト
Onion Messenger は動作中です
連絡先があなたに接続できます
接続
連絡先があなたに接続できる間、表示されます
チャット
プロフィール
画像、鍵、バックアップ
画像を選択
削除
連絡先にはこの画像が表示されます。暗号化して送信されます。
連絡先にはこの名前が表示されます。暗号化して送信されます。
バックグラウンドでの動作
メッセージは相手の端末から直接届くため、このアプリは常に接続できる状態でなければなりません。Androidが電池を節約するためにアプリをスリープさせると、メッセージが遅れたり、届かなかったりします。動作し続けると、電池の消費が少し増えます。
アプリは動作し続けることができます
Androidがアプリをスリープさせることがあります
動作し続けることを許可
Samsungの端末の場合
Samsungは独自のルールでもアプリをスリープさせます。電池の設定でバックグラウンドでの使用制限を開き、スリープさせないアプリにOnion Messengerを追加してください。
電池の設定を開く
続ける
バックアップ
プロフィールの書き出しと読み込み
プロフィールを書き出す
鍵、名前、画像、連絡先、設定、Tor と I2P のアドレスを 1 つの暗号化ファイルに保存します。ファイルとパスワードを持つ人は誰でも内容を読み、あなたになりすますことができます。
プロフィールを読み込む
「プロフィールを書き出す」で作成したファイルを開きます。この端末のプロフィールは置き換えられます。
ファイルを選択
パスワード
%1$s 文字以上。忘れると復元できません。
パスワードを再入力
パスワードが一致しません
メッセージを含める
オフにするとプロフィールと連絡先のみを保存します。ファイルは含まれません。
プロフィールを書き出しました
パスワードが違うか、ファイルが壊れています
使用できる Onion Messenger のバックアップではありません
ファイルの読み取りまたは保存ができませんでした
プロフィールは一度に 1 台の端末でのみ使ってください。2 台がオンラインの場合、メッセージは片方にしか届きません。
このプロフィールを置き換えますか？
書き出していない場合、この端末の現在のプロフィール、連絡先、メッセージは失われます。
置き換える
キャンセル
Tor と同じく、誰と話しているかを隠します。接続に数分かかることがあり、電池の消費も増えます。Tor が使えないときの第二の経路として役立ちます。
通知に名前とメッセージを表示
オフの場合、通知はメッセージが届いたことだけを知らせます。オンの場合、他のアプリや通知履歴から読まれる可能性があります。
新しいメッセージ
メッセージ
名前を変更
この名前はあなたにだけ表示されます。空欄にすると「%1$s」に戻ります。
名前
本人が使っている名前: %1$s
連絡先を削除
%1$s を削除しますか？
この連絡先と、やり取りしたすべてのメッセージがこのデバイスから削除されます。元に戻せません。相手には通知されません。再びメッセージを送るには、相手が新しいリクエストを送る必要があります。
この端末には%1$sさんのファイルを受け取る空き容量がありません。
ファイルを送信
このファイルを送信しますか？
送信前に、場所、日時、機種などの隠れた情報を画像から取り除きます。
ファイルはそのまま送信されます。文書や動画には、名前や場所などの隠れた情報が含まれることがあります。
ファイルを準備中…
ファイルは%1$sまでです
未ダウンロード
%1$s / %2$s
利用できなくなりました
ダウンロード
開く
コピーを保存
ここではファイルは暗号化されています。保存したコピーは暗号化されず、開いたアプリがファイルを保持することもあります。
ファイルを削除
%1$sさんからのファイルです。心当たりがある場合だけ開いてください。信頼する人からのファイルでも有害なことがあります。
この端末にはこのファイルを開けるアプリがありません
自動ダウンロード
これより大きいファイルは「ダウンロード」をタップするまで待ちます。
しない
%1$sまで
連絡先リクエスト
あなたのコードを持つ人は追加をリクエストできます。承認するまで相手には何も伝わりません。
リクエストはありません
自分のコードを持つすべての人からのリクエストを許可
オフにすると、招待された人だけがリクエストできます。
新しい連絡先リクエスト
承認
拒否
すべて拒否
ブロック
%1$s という名前の連絡先がすでにあります。このリクエストは別の鍵を使っているため、別人の可能性があります。
リクエストを送信しています。%1$s さんへのメッセージは、承認されるまで待機します。
リクエストに添えるメッセージ（任意）
招待済み
未確認
確認済み
未確認の連絡先からのファイルや画像は、あなたが求めない限りダウンロードも表示もされません。
注意：%1$s さんに別の鍵が見つかりました。信頼する前に、この連絡先をもう一度確認してください。
招待
24時間以内に1回のリクエストだけに使えるコードです。承認するかどうかは引き続きあなたが決めます。
新しい招待
有効期限：%1$s
取り消す
この招待はもう有効ではありません
ブロック中
ブロックを解除
連絡先を確認
直接会うか通話で、この番号を %1$s さんの端末に表示されている番号と比べてください。同じであれば、間に誰も入り込んでいません。
安全番号
代わりに相手のコードをスキャン
確認済みにする
確認済みを取り消す
一緒にいます
相手の端末から直接このコードをスキャンしました。連絡先は確認済みになります。
自動（推奨）
アプリが Tor Project にあなたの国で使えるブリッジを問い合わせ、つながらない場合は別の種類を試します。この問い合わせは普通のウェブサイトへのアクセスのように見えます。Tor Project とそれを運ぶネットワークには IP アドレスが見えますが、メッセージは決して見えません。
ブリッジを自動で探す
Tor に接続できません
この場所では Tor がブロックされている可能性があります。ブリッジでブロックを回避できます。
別のブリッジを試しています。数分かかることがあります。ブリッジを自分で選ぶこともできます。
この場所ではこのブリッジがブロックされている可能性があります。自動ブリッジか別の種類を試してください。
パスワードを入力してください
ロック解除
パスワードが違います
試行回数が多すぎます。%1$d 秒後にもう一度お試しください。
ロックとプライバシー
パスワードあり
パスワードなし
アプリのパスワード
アプリを開いたときと、バックグラウンドでしばらく経ったときに求められます。これがないと、端末のストレージをコピーしても、プロフィール、連絡先、メッセージ、ファイルは復号できません。忘れるとすべて失われます。誰にも復元できません。
パスワードを設定
パスワードを変更
パスワードを削除
現在のパスワード
新しいパスワード
パスワードは緊急 PIN と異なる必要があります
パスワードを求めるタイミング
アプリを閉じたらすぐ
バックグラウンドで %1$d 分後
今すぐロック
アプリを閉じて鍵を忘れます。もう一度パスワードを入力するまで、何も読めず、メッセージも届きません。
緊急 PIN
パスワードの代わりにこの PIN を入力すると、プロフィール、連絡先、メッセージ、ファイルなど、アプリ内のすべてがすぐに消去されます。その後、アプリはインストールしたばかりのように見えます。元に戻すことはできず、連絡先にも通知されません。
緊急 PIN を設定
緊急 PIN を変更
緊急 PIN を削除
緊急 PIN
PIN をもう一度入力
PIN はパスワードと異なる必要があります
スクリーンショットをブロック
最近使ったアプリの一覧でもアプリの内容を隠します。
アプリのアイコン
ホーム画面でのアプリの見え方です。偽装中は、通知に名前や本文が表示されません。端末の設定には本当の名前が表示されたままです。
電卓
メモ
天気
開いて新着を確認
バックグラウンドで実行中
%1$s のアプリが新しい安全なセッションを開始しました。アプリの再インストール、別の端末への移行、バックアップからの復元のあとにこうなります。%1$s がどれもしていない場合、ほかの誰かが鍵を持っている可能性があります。別の方法で確認してください。
OK
消えるメッセージ
このチャットの新しいメッセージは、選んだ時間がたつと両方の端末から消えます。送ったものは送信時から、受け取ったものは表示されてから数えます。%1$s にも通知され、相手も変更できます。事前にメッセージを撮影されることは防げません。
オフ
%1$d 分
1 時間
1 日
1 週間
メッセージは %1$s 後に消えます
このチャットを隠す
チャットが一覧から消え、通知には名前も本文も表示されません。再び見るには、設定の「ロックとプライバシー」の「隠したチャット」に同じコードを入力します。忘れたコードは復元できません。
コード
コードをもう一度
隠す
このチャットを一覧に再表示
隠したチャット
コードを入力すると、そのコードで隠したチャットが、アプリを 1 分離れるまで表示されます。アプリはコードが正しいかどうかを決して示しません。
表示
隠したチャットを表示中
再び隠す
絵文字
キーボード
アプリを共有
インターネットなしでも誰かに渡す
インターネットなし
このアプリ自身のインストールファイル（%1$s）を、クイック共有、Bluetooth、チャットなど端末が提供する方法で送ります。私たちを経由しないので、ウェブサイトがブロックされている場所でも使えます。
インストールファイルを送る
受け取る人へ
ファイルを開き、Android に聞かれたらインストールを許可してください。信頼できる人からだけ受け取ってください。改ざんされたファイルはあなたを監視するおそれがあります。できれば、これらの数値をウェブサイトのダウンロードページや送信者の端末の表示と照合してください。Android は別の証明書で署名された更新を拒否します。
署名証明書の SHA-256
インストールファイル %1$s の SHA-256
計算中…
インターネットあり
相手がこのコードを読み取るかリンクを開き、ウェブサイトからアプリをダウンロードします。
リンク
送信前に、動画から場所、端末、日付などの隠れた情報を取り除きます。映像と音声は変わりません。
隠れた情報を取り除けませんでした
この動画を十分に解析できず、場所、端末、日付を取り除けませんでした。それらが含まれている可能性があります。誰も危険にさらさない場合にのみ送信してください。
そのまま送信
パスワードを何度も間違えたら消去
この回数だけ続けてパスワードを間違えると、緊急 PIN と同じくアプリ内のすべてが消去されます。ロック画面はそれを知らせず、打ち間違いも数えられます。
%1$d 回間違えたら
しない
ブリッジを渡す
Tor がブロックされている場所では、あなたに使えるブリッジが友人にも使えるかもしれません。信頼できる人にだけ渡してください。持っている人はブリッジを通報してブロックさせることができます。
Tor がブリッジ経由で接続すると、ここに表示されます。
ブリッジの QR コード
使用中のブリッジ %1$d 個
連絡先に送る
%1$s に送信しました
このブリッジを使う
Tor は現在の選択の代わりにこれらのブリッジで再起動します。送り主を信頼できる場合にだけ使ってください。ブリッジはあなたが Tor を使っていることは分かりますが、何をしているかは分かりません。
使う
ブリッジの QR コードを読み取る
新しいバージョン
オン
バージョン %1$s が公開されています
これはバージョン %1$s です。アプリは自動では更新されません。新しいバージョンは最初と同じく手動でインストールします。
新しいバージョンを確認
1 日に 1 回、アプリが Tor 経由で GitHub に公開済みのバージョンを問い合わせます。GitHub に見えるのはあなたではなく Tor の利用者です。何もダウンロードしません。
まだ確認していません: Tor を待っています。
最終確認 %1$s
ウェブサイトか GitHub からダウンロードするか、持っている人に頼んでください。インストール前に、ファイルと証明書をこれらの数値と照合してください。このバージョンに上書きインストールされ、データは保たれます。
リリースノートに別の署名証明書が記載されています。このバージョンはインストールしないでください。私たちが公開したものではない可能性があります。いずれにせよ Android は更新として受け付けません。
ダウンロードページ
リリースノート
アプリ内で写真を撮る
撮影
カメラを切り替え
送信する写真
顔を隠す
顔を探しています…
顔は見つかりませんでした。横顔や遠くの顔は見逃されることがあります。
隠した顔：%1$d。横顔や遠くの顔は見逃されることがあります。
ほかの部分はドラッグで隠せます。枠をタップすると元に戻ります。写真は見たとおりに、隠れた情報なしで送信され、ギャラリーには保存されません。
ぼかし
黒
クイックロック
アプリ内のすべてを今すぐ消去しますか？元に戻せません。
消去
緊急アプリを接続しますか？
%1$s が、このアプリの設定で選んだ緊急動作の実行を許可するよう求めています。他のアプリはアプリを閉じてロックすることしかできません。
接続
緊急ボタン
クイック設定に「クイックロック」タイルを追加するか、Ripple などの緊急アプリを接続してください。どちらも、アプリを開かずにすぐ次の動作をします：
閉じてロック
閉じてロックし、まだなら電卓に偽装
すべて消去（タイルは先に確認）
アプリのパスワードがない場合、閉じても何もロックされません。
緊急アプリは接続されていません。緊急アプリはそのアプリ自身の設定から接続します。
接続中の緊急アプリ：%1$s
接続を解除
アプリが開かれない場合
この日数アプリを開かないと、今書いておくメッセージを送り、すべてを消去できます。前日に通知でお知らせします。カバープロフィールを開いても数えません。
しない
%1$d 日後
その後すべて消去
メッセージの 1 日後、メッセージがなければすぐに。アプリがロックされていても消去できますが、メッセージが送られるのは自分のプロフィールが開いている（パスワードなし、またはロック解除済み）場合のみです。
送るメッセージ
アプリがオンラインになりしだい、選んだ連絡先に送ります。
メッセージ
まだ連絡先がありません。
メッセージを削除
リマインダー
そろそろアプリを開いてください。
カバープロフィール
アプリを開くよう強いられたときのための、名前・アドレス・連絡先が別の 2 つ目のプロフィールです。自分のパスワードの代わりにカバーパスワードを入力すると開き、そこにはパスワードや消去に関するこれらの設定は表示されません。開いている間、自分のプロフィールには何も届きません。このアプリを知っている人には、カバープロフィールの存在を推測されるかもしれません。
カバープロフィールを作成
新しく作り直す
カバープロフィールを削除
カバーパスワード
自分のパスワードや緊急 PIN とは別のものにしてください
アプリのパスワードがあると、偽装したアプリは実際に使える電卓・メモ・天気アプリとして開きます。チャットへ進むには：電卓ではパスワードを数字として入力して = を押します（文字を含むパスワードは = を長押し）。メモではそれを検索し、天気では都市名を長押しして都市として入力します。緊急 PIN とカバーパスワードもそこで使えます。間違ったコードでは何も表示されません。
エラー
完了
削除
タイトル
メモ
メモを検索
メモはありません
メモが見つかりません
新しいメモ
晴れ
晴れ時々曇り
曇り
雨
にわか雨
都市を選択
オフライン · %1$s に更新
都市
設定
上でアプリのパスワードを設定すると、偽装したアプリはチャットではなく、実際に使える電卓・メモ・天気アプリとして開きます。
ボイスメッセージ
声の聞こえ方を選んでください。送信前にこのスマートフォンで変えられ、変えた声だけが送られます。
自分の声
女性
男性
子ども
低い声
ロボット
あなたを知らない人には分かりにくくなります。専門家には通用しません。変えた声の高さは一部元に戻せ、なまりや話し方、言葉はそのまま残ります。ロボットが最も大きく変わります。
あなた自身の声が送られます。声を知っている人や録音を持つ人は、あなたと分かります。
録音
停止
録音中 %1$d:%2$02d
声を変えています…
試聴
録音し直す
マイクを使えないか、声を変えられませんでした。
再生
再生できません
返信
あなた
返信しない
このスマートフォンで削除
全員から削除
全員から削除しますか？
メッセージはここで削除され、相手に届き次第、相手のスマートフォンからもファイルごと削除されます。相手がすでに読んだり、コピーや保存をしたりしたものは残り、改変されたアプリはこの要求を無視する可能性があります。
メッセージの操作
個人メモ
自分だけのものです。送信されず、このスマートフォンに暗号化して保存され、メッセージを含むバックアップにのみ入ります。
メモを書く
メモを追加
絵文字
データ節約
写真は最大 1024 ピクセル、動画は 360p・毎秒 15 コマ、音声は低めの品質で送ります。モバイルデータでは、確認なしに何もダウンロードしません。
接続チェック
妨げになっているかもしれないこと
Android とアプリがすでに知っている情報だけで、メッセージを妨げがちな原因を調べます。調べるために何かを送ることはありません。
このスマートフォン
ネットワークなし
Wi-Fi かモバイルデータをオンにしてください。Bluetooth がオンなら、近くの連絡先とはつながります。
%1$sに接続していますが、インターネットにつながりません
Android はこのネットワークでインターネットに接続できませんでした。ホテルやカフェのようなログインページ、または遮断が原因かもしれません。ブラウザを開いて確かめるか、別のネットワークを試してください。
%1$sでインターネットに接続中
Android のデータセーバーがバックグラウンドでアプリを止めています
この場合、メッセージはアプリを開いている間しか届きません。Android の設定で、Onion Messenger にデータの無制限利用を許可してください。
バッテリーの最適化でメッセージが遅れることがあります
Android がアプリを休止させ、メッセージが遅れて届くことがあります。
時計は自動設定：%1$s
時計は手動設定：%1$s
日付や時刻が 1 時間ほど以上ずれていると、Tor は接続できません。タイムゾーンも含めて確認するか、自動設定にしてください。
Tor が長い間接続を試みています。ここでは遮断されているかもしれません。ブリッジを試してください。
Tor が %1$s で長い間接続を試みています。別の種類のブリッジを試してください。
オンになっている接続がありません。
連絡先
最近、連絡がつかなかった連絡先はありません。
連絡がつかない連絡先：%1$d
相手のスマートフォンが電源オフかオフラインなのかもしれません。メッセージは待機し、つながりしだい送られます。
データ
スマートフォンの起動以来、このアプリが使った量：%1$s
データ節約はオンです。写真・動画・ボイスメッセージをさらに小さくして送り、モバイルデータでは確認なしに何もダウンロードしません。
データ節約はオフです。データとダウンロードでオンにできます。
VPN
Wi-Fi
モバイルデータ
安全ガイド
身を守るためのアドバイス
身を守るための短いアドバイスです。アプリに含まれているので、インターネットなしで読めます。
守れること、守れないこと
Onion Messenger は、何を誰に書いたかを途中のネットワークから隠し、それを渡せるサーバーも持ちません。すでにスパイウェアが入ったスマートフォン、画面を見ている人、そして何でもコピーや撮影ができるやり取りの相手からは守れません。誰も独立して監査していない試験的なベータ版です。
本当に本人か確かめる
誰でもどんな名前でも名乗れます。直接会うか、声で本人とわかる通話でコードを比べ、連絡先を確認済みにしてください。確認済みの連絡先の鍵が変わったと警告が出たら、大切なことを書く前に別の方法で本人に確かめてください。
アプリをロックする
アプリのパスワードを設定し、アプリを閉じたらすぐに求めるようにしてください。パスワードの代わりに緊急 PIN を入力すると、すべてが消去されます。アイコンを電卓、メモ、天気に見せかけることができ、アプリは実際にそのように動き、あなたのコードでのみチャットが開きます。
スマートフォンを取り上げられるおそれがあるとき
大切なチャットでは消えるメッセージを使い、不要なものは削除してください。クイック設定にクイックロックのタイルを追加すれば、ワンタッチでアプリを閉じられます。アプリを開くよう強要されるおそれがあるなら、2 つ目のパスワードで無害な連絡先だけのカバープロフィールが開きます。スマートフォンが戻らないおそれがあるなら、何日も開かなかったときの消去を選んでください。
写真・動画・声
送信前に写真とほとんどの動画から場所・機器・日時を取り除きますが、写っているものがあなたを明かすことがあります。顔、道路標識、窓、制服などです。必要ないものは隠してください。変えた声は知らない人にはわかりにくくなりますが、専門家には通用せず、言葉や話し方はそのまま残ります。
居場所を知られない
Tor と I2P はあなたの居場所を明かしません。直接接続は相手にインターネット上のアドレスを見せるもので、特定の人に許可するまでオフです。完全には信頼できない相手には決して許可しないでください。Wi-Fi と Bluetooth は近くの人に誰かがアプリを使っていることを知らせるので、必要なときだけオンにしてください。
インターネットが検閲されているとき
Tor が接続できないときは、ブリッジの設定で自動ブリッジか Snowflake を選び、接続チェックを開いてください。インターネットがなくても、近くの連絡先とは Wi-Fi や Bluetooth でやり取りでき、アプリや使えるブリッジをスマートフォンからスマートフォンへ渡せます。
アプリを安全に入手する
公式サイト、GitHub、または信頼できる人からのみインストールし、アプリを共有に表示される証明書のフィンガープリントを比べてください。ほかから入手したコピーは改変されているかもしれません。バックアップは強いパスワードで守り、スマートフォン自体には置かないでください。
あなたのスマートフォン
Android を最新に保ち、画面ロックを使い、不要なアプリは入れないでください。画面を読み取れるアプリ、たとえば作り手のわからないキーボードやユーザー補助ツールは、メッセージも読めます。
データとダウンロード
写真・動画・音声の送信
標準
写真は最大 1600 ピクセル、動画は 480p、音声はクリア。スマートフォンの画面には十分です。
オリジナル
写真と動画をそのまま、隠れた情報だけを取り除いて送ります。データを最も多く使います。
上で選んだサイズに小さくして送ります。
まず小さくするので、1 分ほどかかることがあります。その間チャットを開いたままにしてください。
オリジナルを送信
動画を小さくできませんでした
このスマートフォンでは再エンコードできませんでした。隠れた情報は取り除いたまま送れますが、データを多く使います。
写真
動画
音声あり
音声なし
録画を開始
録画を停止
この動画を送信しますか？
アプリ内で録画し、ギャラリーには保存しません。送信前に場所・機器・日時を取り除きます。
動画の顔を隠す
顔を探しています… %1$d%%
%2$d か所中 %1$d か所で顔が見つかりました。横顔、後ろ向き、遠くの顔は見落とすことがあるので、手で指定してください。
顔は見つかりませんでした。横顔、後ろ向き、遠くの顔は見落とすことがあるので、手で指定してください。
スライダーで、送信される状態のままどの場面でも確認できます。ドラッグすると動画全体でその範囲を隠し、枠をタップすると解除します。
1 か所以外をすべてぼかす
はっきり残す範囲をドラッグしてください。それ以外はすべてぼかされ、範囲内の顔も隠されたままです。
最小
写真は最大 800 ピクセル、動画は 240p・毎秒 12 フレーム、音声は最低音質。遅い、遮断された、または高価な回線向けです。モバイルデータでは確認なしに何もダウンロードしません。
約 %1$s
通話
通話にはマイクが必要です。Android のアプリ設定で許可できます。
発信中…
呼び出し中…
着信
応答
拒否
終了
ミュート
スピーカー
%1$s 経由
ローカル Wi-Fi
インターネット
通話終了
拒否されました
話し中
応答なし
現在つながりません
接続が切れました
不在着信
通話
通話中
通話中
発信者はアプリで表示されます。
声: %1$s
発信
キャンセル
相手に見える映像
顔を探しています…
カメラをオフにすると、相手には声だけが届きます。
カメラをオン
カメラをオフ
カメラを切り替え
顔：%1$s
中央以外をぼかす
横向きや遠くの顔は見逃すことがあります。隅の映像がそのまま送られます。
隠さない
ファイルや写真を追加
カメラ
切り替え'''
T['ar']='''رجوع
تعذّر فتح بياناتك
تعذّرت قراءة التخزين المشفّر على هذا الجهاز. لم يُحذف أي شيء ولم يُستبدل.
مرحبًا بك في Onion Messenger
تنتقل الرسائل مباشرة بين الأجهزة، بلا حساب ولا خادم. اختر الاسم الذي ستراه جهات اتصالك.
هذا إصدار تجريبي لم يخضع لتدقيق أمني مستقل. لا تعتمد عليه إذا كانت سلامتك مرهونة بالسرية.
اسمك
إنشاء ملف شخصي
Wi-Fi
بلوتوث
IP مباشر
متوقف
جارٍ الاتصال: %1$d%%
لا توجد شبكة
مفعّل
شغّل البلوتوث واسمح بالوصول
غير مدعوم على هذا الجهاز
خطأ: %1$s
أنت غير متصل
اتصال
قطع الاتصال
جميع الاتصالات متوقفة في الإعدادات
الإعدادات
لا توجد جهات اتصال بعد
شارك رمزك أو أضف رمز شخص آخر. يمكنكما تبادل الرسائل بعد قبول الطلب.
رمزي
إضافة جهة اتصال
لا توجد رسائل بعد
أنت: %1$s
دع جهة اتصالك تمسح هذا الرمز، أو أرسله عبر وسيلة تثقان بها معًا.
ليس لديك عنوان بعد. إلى أن يتصل Tor أو I2P للمرة الأولى، يعمل هذا الرمز عن قرب فقط عبر Wi-Fi أو البلوتوث.
رمز QR يحتوي على رمز الاتصال الخاص بك
عنوانك
بصمة المفاتيح
نسخ
مشاركة
رمز اتصال Onion Messenger
تضمين عنوان IP الخاص بي
كل من يرى هذا الرمز سيعرف عنوان IP الخاص بك.
مسح رمز QR
وجّه الكاميرا نحو رمز جهة اتصالك
رمز الاتصال
رمز الاتصال هذا غير صالح
هذا رمزك أنت
تستخدم جهة الاتصال هذه اتصالات لا يدعمها هذا الإصدار
إذا لم يأتِ هذا الرمز مباشرة من شاشة جهة اتصالك، فقارنا البصمة معًا.
رسالة
إرسال
قيد الانتظار
تم التسليم
ألقِ التحية على %1$s
يتعذّر الوصول إلى %1$s الآن. تُرسل الرسائل المنتظرة تلقائيًا.
لم يقبل %1$s رسائلك. هل أُضيف رمزك لديه؟
المفاتيح الموجودة في هذا العنوان لا تخص %1$s. لم يُرسل أي شيء. اطلب رمزًا جديدًا.
هذه الرسالة طويلة جدًا
تفاصيل جهة الاتصال
العناوين
لا عناوين معروفة
السماح بالاتصال المباشر
أسرع من Tor، لكنك أنت و%1$s سترى كل منكما عنوان IP للآخر. يجب أن يسمح كلاكما بذلك.
الاتصالات
يخفي مكانك ومن تتحدث إليه. موصى به.
يجد جهات الاتصال على الشبكة نفسها حتى بلا إنترنت. يمكن للآخرين على الشبكة معرفة أنك تستخدم هذا التطبيق.
يجد جهات الاتصال على بُعد أمتار قليلة حتى بلا إنترنت. يمكن للأشخاص القريبين معرفة أن أحدًا يستخدم هذا التطبيق.
يتصل عبر الإنترنت بدون Tor، فقط مع جهات الاتصال التي تسمح لها. يمكنهم هم ومشغّلو الشبكة رؤية عنوان IP الخاص بك.
المنفذ
العنوان العام (اختياري)
املأ هذا الحقل إذا كان جهاز التوجيه يحوّل المنفذ %1$s إلى هذا الجهاز.
حفظ
جسر Tor
استخدم جسرًا إذا كان Tor محجوبًا في مكانك.
بدون جسر
obfs4 المدمج
Snowflake المدمج
جسوري الخاصة
الجسور، واحد في كل سطر
احصل عليها من bridges.torproject.org أو من @GetBridgesBot على تيليجرام.
هذا الجسر غير صالح
اللغة
لغة النظام
Onion Messenger قيد التشغيل
يمكن لجهات اتصالك الوصول إليك
الاتصال
يظهر ما دام بإمكان جهات اتصالك الوصول إليك
المحادثات
الملف الشخصي
الصورة والمفاتيح والنسخة الاحتياطية
اختيار صورة
إزالة
ترى جهات اتصالك هذه الصورة، وتُرسل إليها مشفّرة.
ترى جهات اتصالك هذا الاسم، ويُرسل إليها مشفّرًا.
العمل في الخلفية
تصل الرسائل مباشرةً من الهاتف الآخر، لذا يجب أن يبقى هذا التطبيق متاحًا للاتصال. قد يضعه Android في وضع السكون لتوفير البطارية، فتصل الرسائل متأخرة أو لا تصل أبدًا. يستهلك البقاء نشطًا قدرًا أكبر قليلًا من البطارية.
يمكن للتطبيق أن يبقى نشطًا
قد يضع Android التطبيق في وضع السكون
السماح بالبقاء نشطًا
على هواتف Samsung
تضع Samsung التطبيقات في وضع السكون وفق قواعدها الخاصة أيضًا. في إعدادات البطارية، افتح حدود الاستخدام في الخلفية وأضف Onion Messenger إلى التطبيقات التي لا تدخل في وضع السكون أبدًا.
فتح إعدادات البطارية
متابعة
نسخة احتياطية
تصدير ملفك الشخصي أو استيراده
تصدير الملف الشخصي
يحفظ مفاتيحك واسمك وصورتك وجهات اتصالك وإعداداتك وعنواني Tor وI2P في ملف واحد مشفّر. كل من يملك الملف وكلمة المرور يمكنه قراءته وانتحال شخصيتك.
استيراد ملف شخصي
يفتح ملفًا أُنشئ عبر «تصدير الملف الشخصي»، ويحل محل الملف الشخصي على هذا الجهاز.
اختيار ملف
كلمة المرور
%1$s أحرف على الأقل. لا يمكن استعادتها إذا نسيتها.
تكرار كلمة المرور
كلمتا المرور غير متطابقتين
تضمين الرسائل
أوقف هذا الخيار لحفظ ملفك الشخصي وجهات اتصالك فقط. لا تُضمَّن الملفات أبدًا.
تم تصدير الملف الشخصي
كلمة المرور خاطئة أو الملف تالف
هذه ليست نسخة احتياطية صالحة من Onion Messenger
تعذّرت قراءة الملف أو حفظه
استخدم الملف الشخصي على جهاز واحد في كل مرة. إذا كان جهازان متصلين، تصل الرسائل إلى أحدهما فقط.
استبدال هذا الملف الشخصي؟
ستفقد الملف الشخصي وجهات الاتصال والرسائل الحالية على هذا الجهاز ما لم تكن قد صدّرتها.
استبدال
إلغاء
مثل Tor، يخفي مع من تتحدث. قد يستغرق الاتصال بضع دقائق ويستهلك بطارية أكثر. مفيد كطريق ثانٍ إذا تعطّل Tor.
إظهار الأسماء والرسائل في الإشعارات
عند الإيقاف، تخبرك الإشعارات بوصول رسالة فقط. عند التشغيل، قد تتمكن تطبيقات أخرى وسجل الإشعارات من قراءتها.
رسالة جديدة
الرسائل
إعادة التسمية
أنت وحدك ترى هذا الاسم. اتركه فارغًا للعودة إلى “%1$s”.
الاسم
الاسم الذي اختاره لنفسه: %1$s
إزالة جهة الاتصال
هل تريد إزالة %1$s؟
ستُحذف جهة الاتصال وجميع الرسائل معها من هذا الجهاز، ولا يمكن التراجع عن ذلك. لن يصلها أي إشعار. ولمراسلتك من جديد عليها إرسال طلب جديد.
لا توجد مساحة خالية كافية على هذا الجهاز لملفات %1$s.
إرسال ملف
إرسال هذا الملف؟
يُزال المكان والوقت والجهاز وغيرها من التفاصيل المخفية من الصورة قبل إرسالها.
يُرسَل الملف كما هو تمامًا. قد تحتوي المستندات ومقاطع الفيديو على تفاصيل مخفية، مثل اسمك أو مكان ما.
جارٍ تحضير الملف…
الحد الأقصى لحجم الملفات %1$s
لم يُنزَّل بعد
%1$s من %2$s
لم يعد متاحًا
تنزيل
فتح
حفظ نسخة
الملف هنا مشفَّر. النسخة المحفوظة ليست مشفَّرة، وقد يحتفظ به التطبيق الذي تفتحه به.
حذف الملف
هذا الملف من %1$s. لا تفتحه إلا إذا كنت تنتظره: قد تكون الملفات ضارة حتى لو جاءت من أشخاص تثق بهم.
لا يوجد تطبيق على هذا الجهاز يمكنه فتح هذا الملف
التنزيل التلقائي
تنتظر الملفات الأكبر حتى تضغط على «تنزيل».
أبدًا
حتى %1$s
طلبات الاتصال
يمكن لمن لديه رمزك أن يطلب إضافته. لن يعرف شيئًا حتى تقبل.
لا توجد طلبات
السماح بالطلبات من أي شخص لديه رمزي
عند الإيقاف، لا يمكن إلا لمن لديه دعوة أن يرسل طلبًا.
طلب اتصال جديد
قبول
رفض
رفض الكل
حظر
لديك بالفعل جهة اتصال باسم %1$s. يأتي هذا الطلب بمفاتيح أخرى، لذا قد يكون من شخص آخر.
طلبك في الطريق. تنتظر الرسائل إلى %1$s حتى يُقبل الطلب.
رسالة مع الطلب (اختيارية)
بدعوة
غير موثّق
موثّق
لا تُنزَّل الملفات والصور من جهات الاتصال غير الموثّقة ولا تُعرض أبدًا ما لم تطلب ذلك.
انتبه: ظهرت مفاتيح أخرى لـ %1$s. تحقّق من جهة الاتصال هذه مجددًا قبل أن تثق بها.
الدعوات
رمز صالح لطلب واحد خلال 24 ساعة. يبقى قرار القبول لك.
دعوة جديدة
صالحة حتى %1$s
إلغاء الدعوة
لم تعد هذه الدعوة صالحة
المحظورون
إلغاء الحظر
التحقق من جهة الاتصال
قارن هذا الرقم بالرقم الظاهر على هاتف %1$s، وجهًا لوجه أو في مكالمة. إذا تطابق الرقمان فلا أحد يتدخل بينكما.
رقم الأمان
مسح رمز الطرف الآخر بدلًا من ذلك
وضع علامة موثّق
إزالة التوثيق
نحن معًا
مسحتُ هذا الرمز من هاتف الشخص نفسه. ستُوضع على جهة الاتصال علامة موثّق.
تلقائي (موصى به)
يسأل التطبيق مشروع Tor عن الجسور التي تعمل في بلدك، ويجرّب نوعًا آخر إن لم يتصل أحدها. يبدو الطلب كزيارة لموقع ويب عادي. يرى مشروع Tor والشبكة التي تنقل الطلب عنوان IP الخاص بك، ولا يريان رسائلك أبدًا.
البحث عن جسور تلقائيًا
تعذّر اتصال Tor
قد يكون Tor محجوبًا في مكانك. يمكن للجسر تجاوز الحجب.
جارٍ تجربة جسور أخرى. قد يستغرق ذلك بضع دقائق. يمكنك أيضًا اختيار جسر بنفسك.
قد يكون هذا الجسر محجوبًا في مكانك. جرّب الجسور التلقائية أو نوعًا آخر.
أدخل كلمة المرور
فتح القفل
كلمة المرور غير صحيحة
محاولات كثيرة جدًا. أعد المحاولة بعد %1$d ث.
القفل والخصوصية
كلمة المرور مفعّلة
بدون كلمة مرور
كلمة مرور التطبيق
تُطلب عند فتح التطبيق وبعد مدة في الخلفية. بدونها لا يمكن فك تشفير ملفك الشخصي وجهات اتصالك ورسائلك وملفاتك، حتى من نسخة من ذاكرة الهاتف. إن نسيتها ضاع كل شيء: لا يمكن لأحد استعادتها.
تعيين كلمة مرور
تغيير كلمة المرور
إزالة كلمة المرور
كلمة المرور الحالية
كلمة المرور الجديدة
يجب أن تختلف كلمة المرور عن رمز PIN للطوارئ
طلب كلمة المرور
فور إغلاق التطبيق
بعد %1$d دقيقة في الخلفية
القفل الآن
يغلق التطبيق وينسى المفتاح. إلى أن تُدخل كلمة المرور من جديد، لا يمكن قراءة أي شيء ولا تصل أي رسائل.
رمز PIN للطوارئ
إدخال هذا الرمز بدل كلمة المرور يمحو فورًا كل ما في التطبيق: الملف الشخصي وجهات الاتصال والرسائل والملفات. بعد ذلك يبدو التطبيق كأنه مثبّت حديثًا. لا يمكن التراجع عن ذلك، ولا تُبلَّغ جهات اتصالك.
تعيين رمز PIN للطوارئ
تغيير رمز PIN للطوارئ
إزالة رمز PIN للطوارئ
رمز PIN للطوارئ
أعد إدخال الرمز
يجب أن يختلف الرمز عن كلمة المرور
منع لقطات الشاشة
يخفي أيضًا محتوى التطبيق في قائمة التطبيقات الأخيرة.
أيقونة التطبيق
كيف يظهر التطبيق على الشاشة الرئيسية. أثناء التمويه لا تعرض الإشعارات أسماء ولا نصوصًا. تبقى إعدادات الهاتف تُظهر الاسم الحقيقي.
الآلة الحاسبة
الملاحظات
الطقس
افتح لترى الجديد
يعمل في الخلفية
بدأ تطبيق %1$s جلسة آمنة جديدة. يحدث هذا بعد إعادة تثبيت التطبيق أو نقله إلى هاتف آخر أو استعادته من نسخة احتياطية. إن لم يفعل %1$s شيئًا من ذلك، فقد يملك شخص آخر مفاتيحه: اسأله بطريقة أخرى.
حسنًا
الرسائل المؤقتة
تختفي الرسائل الجديدة في هذه المحادثة من الهاتفين بعد المدة المختارة: الرسائل المرسلة من لحظة الإرسال، والمستلمة بعد رؤيتها. يُبلَّغ %1$s ويمكنه تغييرها أيضًا. لا شيء يمنع أحدًا من تصوير رسالة قبل ذلك.
إيقاف
%1$d دقيقة
ساعة واحدة
يوم واحد
أسبوع واحد
تختفي الرسائل بعد %1$s
إخفاء هذه المحادثة
تختفي المحادثة من القائمة، ولا تُظهر إشعاراتها اسمًا ولا نصًا. لرؤيتها مجددًا، أدخل الرمز نفسه في الإعدادات، القفل والخصوصية، المحادثات المخفية. لا يمكن استعادة رمز منسي.
الرمز
أعد إدخال الرمز
إخفاء
إظهار هذه المحادثة في القائمة مجددًا
المحادثات المخفية
أدخل رمزًا لإظهار المحادثات المخفية به، إلى أن تغادر التطبيق لمدة دقيقة. لا يقول التطبيق أبدًا إن كان الرمز صحيحًا.
إظهار
المحادثات المخفية ظاهرة
إخفاء مجددًا
الرموز التعبيرية
لوحة المفاتيح
مشاركة التطبيق
أعطه لشخص ما، حتى دون إنترنت
دون إنترنت
يرسل ملف تثبيت هذا التطبيق نفسه، %1$s، عبر المشاركة السريعة أو البلوتوث أو محادثة أو أي وسيلة أخرى يوفرها هاتفك. لا يمر شيء عبرنا، لذلك يعمل حتى حيث يكون الموقع محجوبًا.
إرسال ملف التثبيت
لمن يستلمه
افتح الملف واسمح بالتثبيت عندما يطلب أندرويد ذلك. لا تقبله إلا ممن تثق به: قد يتجسس عليك ملف معدَّل. إن أمكن، قارن هذه الأرقام بما في صفحة التنزيل على الموقع أو على هاتف المرسل. يرفض أندرويد التحديثات الموقعة بشهادة أخرى.
شهادة التوقيع، SHA-256
ملف التثبيت %1$s، SHA-256
جارٍ الحساب…
مع الإنترنت
يمسح الشخص الآخر هذا الرمز أو يفتح الرابط، وينزّل التطبيق من الموقع.
الرابط
يُزال المكان والجهاز والتواريخ وتفاصيل مخفية أخرى من الفيديو قبل إرساله. لا تتغير الصورة والصوت.
لم تُزَل التفاصيل المخفية
لم يتمكن التطبيق من فهم هذا الفيديو بما يكفي لإزالة المكان والجهاز والتواريخ. قد تكون ما زالت فيه. لا ترسله إلا إذا كان ذلك لا يعرّض أحدًا للخطر.
إرساله كما هو
المسح بعد كلمات مرور خاطئة
بعد هذا العدد من كلمات المرور الخاطئة المتتالية، يُمسح كل ما في التطبيق كما مع رمز PIN للطوارئ. لا تذكر شاشة القفل ذلك، وزلّة الإصبع تُحسب أيضًا.
بعد %1$d كلمات مرور خاطئة
أبدًا
مرّر جسورك
حيث يُحجب Tor، قد تعمل الجسور التي تعمل لديك عند صديق أيضًا. لا تعطها إلا لمن تثق بهم: من يملكها يمكنه الإبلاغ عنها لتُحجب.
تظهر هنا بعد أن يتصل Tor عبر الجسور.
رمز QR للجسور
%1$d جسور قيد الاستخدام
إرسال إلى جهة اتصال
أُرسلت إلى %1$s
استخدام هذه الجسور
سيُعاد تشغيل Tor بهذه الجسور بدل اختيارك الحالي. لا تستخدمها إلا إذا كنت تثق بمن أرسلها: يرى الجسر أنك تستخدم Tor، لكن لا يرى ما تفعله.
استخدامها
مسح رمز QR للجسور
الإصدارات الجديدة
مفعّل
الإصدار %1$s متاح
هذا هو الإصدار %1$s. لا يحدّث التطبيق نفسه: تُثبَّت الإصدارات الجديدة يدويًا كما في المرة الأولى.
البحث عن إصدارات جديدة
مرة في اليوم يسأل التطبيق GitHub عبر Tor عن الإصدارات المنشورة. يرى GitHub مستخدمًا لـ Tor لا أنت. لا يُنزَّل شيء.
لم يُبحث بعد: بانتظار Tor.
آخر بحث %1$s
نزّله من الموقع أو من GitHub، أو اطلبه ممن لديه. قبل التثبيت، قارن الملف والشهادة بهذه الأرقام. يُثبَّت فوق هذا الإصدار ويحتفظ ببياناتك.
تذكر ملاحظات الإصدار شهادة توقيع أخرى. لا تثبّت هذا الإصدار: قد لا يكون منا. وسيرفضه أندرويد كتحديث على أي حال.
صفحة التنزيل
ملاحظات الإصدار
التقاط صورة داخل التطبيق
التقط الصورة
تبديل الكاميرا
الصورة المراد إرسالها
إخفاء الوجوه
جارٍ البحث عن الوجوه…
لم يُعثر على وجوه. قد تفوت الوجوه الجانبية أو البعيدة.
الوجوه المخفاة: %1$d. قد تفوت الوجوه الجانبية أو البعيدة.
اسحب فوق أي شيء آخر لإخفائه، واضغط على إطار لإلغاء إخفائه. تُرسل الصورة كما تراها، دون تفاصيل مخفية، ولا تُحفظ في المعرض.
تمويه
أسود
قفل سريع
هل تريد محو كل ما في التطبيق الآن؟ لا يمكن التراجع عن ذلك.
محو
هل تريد ربط تطبيق طوارئ؟
يطلب %1$s السماح له بتشغيل إجراء الطوارئ المختار في إعدادات هذا التطبيق. التطبيقات الأخرى يمكنها فقط إغلاقه وقفله.
ربط
زر الطوارئ
أضف مربع «قفل سريع» إلى الإعدادات السريعة، أو اربط تطبيق طوارئ مثل Ripple. أيٌّ منهما يقوم فورًا بما يلي دون فتح التطبيق:
الإغلاق والقفل
الإغلاق والقفل والتمويه كآلة حاسبة، إن لم يكن مموّهًا
محو كل شيء (المربع يسأل أولًا)
بدون كلمة مرور للتطبيق، لا يقفل الإغلاق أي شيء.
لا يوجد تطبيق طوارئ مرتبط. يرتبط تطبيق الطوارئ من إعداداته الخاصة.
تطبيق الطوارئ المرتبط: %1$s
فصل
إذا لم يُفتح التطبيق
إذا لم تفتح التطبيق طوال هذه الأيام، يمكنه إرسال رسالة تكتبها الآن، ومحو كل شيء. يذكّرك إشعار قبل ذلك بيوم. فتح الملف الشخصي البديل لا يُحتسب.
أبدًا
بعد %1$d أيام
ثم محو كل شيء
بعد الرسالة بيوم، أو فورًا إن لم تكن هناك رسالة. يعمل المحو حتى والتطبيق مقفل؛ أما الرسالة فلا تُرسل إلا إذا كان ملفك مفتوحًا، دون كلمة مرور أو بعد فتح القفل.
الرسالة المراد إرسالها
تُرسل إلى جهات الاتصال التي تختارها، فور اتصال التطبيق بالشبكة.
الرسالة
لا توجد جهات اتصال بعد.
إزالة الرسالة
تذكيرات
حان وقت فتح التطبيق مرة أخرى.
ملف شخصي بديل
ملف شخصي ثانٍ منفصل، باسمه وعنوانه وجهات اتصاله، لحالات إجبارك على فتح التطبيق. تفتحه كلمة المرور البديلة عند كتابتها بدل كلمتك، ولا تظهر فيه إعدادات كلمات المرور والمحو هذه. أثناء فتحه لا يصل شيء إلى ملفك الحقيقي. من يعرف هذا التطبيق قد يخمّن وجود ملف بديل.
إعداد ملف شخصي بديل
إنشاء ملف جديد
حذف الملف البديل
كلمة المرور البديلة
يجب أن تختلف عن كلمة مرورك ورمز PIN للطوارئ
مع كلمة مرور للتطبيق، يُفتح التطبيق المموّه كآلة حاسبة أو ملاحظات أو طقس تعمل فعلًا. للوصول إلى محادثاتك: في الآلة الحاسبة اكتب كلمة المرور كرقم واضغط = (اضغط مطولًا على = لكلمة مرور فيها حروف)؛ في الملاحظات ابحث عنها؛ في الطقس اضغط مطولًا على اسم المدينة واكتبها كمدينة. يعمل رمز PIN للطوارئ وكلمة المرور البديلة هناك أيضًا. الرمز الخاطئ لا يُظهر شيئًا.
خطأ
تم
حذف
العنوان
ملاحظة
البحث في الملاحظات
لا توجد ملاحظات
لم يُعثر على ملاحظات
ملاحظة جديدة
مشمس
غائم جزئيًا
غائم
مطر
زخات
اختر مدينة
غير متصل · آخر تحديث %1$s
المدينة
تعيين
عيّن كلمة مرور للتطبيق أعلاه ليُفتح التطبيق المموّه كآلة حاسبة أو ملاحظات أو طقس تعمل فعلًا، بدل فتح محادثاتك مباشرة.
رسالة صوتية
اختر كيف يبدو صوتك. يُغيَّر على هذا الهاتف قبل الإرسال، ولا يُرسل إلا الصوت المُغيَّر.
صوتي
امرأة
رجل
طفل
عميق
روبوت
يصعّب على من لا يعرفك أن يتعرّف عليك. لا يصمد أمام خبير: يمكن عكس تغيير طبقة الصوت جزئيًا، وتبقى لهجتك وطريقة كلامك وكلماتك. الروبوت يغيّر أكثر.
سيُرسل صوتك الحقيقي. من يعرفه أو لديه تسجيل له يمكنه التعرّف عليك.
تسجيل
إيقاف
جارٍ التسجيل %1$d:%2$02d
جارٍ تغيير الصوت…
استماع
إعادة التسجيل
تعذّر استخدام الميكروفون أو تغيير الصوت.
تشغيل
لا يمكن تشغيلها
رد
أنت
بلا رد
حذف من هذا الهاتف
حذف لدى الجميع
حذف لدى الجميع؟
تُحذف الرسالة هنا، ومن هاتف الطرف الآخر أيضًا مع ملفها حالما يمكن الوصول إليه. ما قرأه أو نسخه أو حفظه يبقى لديه، وقد يتجاهل تطبيق معدَّل هذا الطلب.
إجراءات الرسالة
ملاحظات شخصية
لك وحدك. لا تُرسل أبدًا، وتُحفظ مشفّرة على هذا الهاتف، ولا تدخل النسخة الاحتياطية إلا إذا تضمّنت الرسائل.
اكتب ملاحظة
إضافة ملاحظة
رمز تعبيري
توفير البيانات
صور حتى 1024 بكسل، وفيديو بدقة 360p و15 إطارًا في الثانية، وصوت بجودة أقل. على بيانات الجوال، لا يُنزَّل شيء دون سؤال.
فحص الاتصال
ما قد يعيق الاتصال
يفحص ما يوقف الرسائل عادةً، مستخدمًا فقط ما يعرفه Android والتطبيق مسبقًا. لا يُرسل أي شيء للفحص.
هذا الهاتف
لا توجد شبكة
شغّل Wi-Fi أو بيانات الجوال. يبقى الوصول إلى جهات الاتصال القريبة ممكنًا عبر البلوتوث إن كان مشغّلًا.
متصل بـ %1$s لكن دون إنترنت
لم يتمكن Android من الوصول إلى الإنترنت على هذه الشبكة. قد تكون هناك صفحة تسجيل دخول، كما في الفنادق والمقاهي، أو حجب. افتح متصفحًا لترى، أو جرّب شبكة أخرى.
إنترنت عبر %1$s
موفّر البيانات في Android يمنع التطبيق في الخلفية
عندها لا تصل الرسائل إلا والتطبيق مفتوح. في إعدادات Android، اسمح لـ Onion Messenger باستخدام البيانات دون قيود.
تحسين البطارية قد يؤخر الرسائل
قد يضع Android التطبيق في وضع السكون، فتصل الرسائل متأخرة.
الساعة مضبوطة تلقائيًا: %1$s
الساعة مضبوطة يدويًا: %1$s
إذا كان التاريخ أو الوقت خاطئًا بأكثر من ساعة تقريبًا، لا يستطيع Tor الاتصال. تحقق منهما ومن المنطقة الزمنية، أو اجعلهما تلقائيين.
يحاول Tor منذ وقت طويل، فربما هو محجوب هنا. جرّب جسرًا.
يحاول Tor منذ وقت طويل عبر %1$s. جرّب نوعًا آخر من الجسور.
لا يوجد أي اتصال مشغّل.
جهات الاتصال
لم تكن أي جهة اتصال بعيدة المنال مؤخرًا.
جهات اتصال يتعذر الوصول إليها: %1$d
ربما هواتفهم مطفأة أو غير متصلة. تنتظر الرسائل وتُرسل حالما يمكن الوصول إليهم.
البيانات
ما استخدمه التطبيق منذ تشغيل الهاتف: %1$s
توفير البيانات مفعّل: تُرسل الصور والفيديو والرسائل الصوتية بحجم أصغر، وعلى بيانات الجوال لا يُنزَّل شيء دون سؤال.
توفير البيانات معطّل. يمكن تفعيله من البيانات والتنزيلات.
VPN
Wi-Fi
بيانات الجوال
دليل الأمان
نصائح للبقاء بأمان
نصائح قصيرة للبقاء بأمان. هي جزء من التطبيق، فيمكن قراءتها دون إنترنت.
ما يحميه وما لا يحميه
يُخفي Onion Messenger ما تكتبه ولمن تكتب عن الشبكات الوسيطة، ولا يملك خادمًا يمكنه تسليم ذلك. لا يحميك من هاتف عليه برنامج تجسس أصلًا، ولا ممن يرى شاشتك، ولا من الشخص الذي تكتب إليه، فهو يستطيع نسخ أي شيء أو تصويره. إنه إصدار تجريبي لم يدققه أحد بشكل مستقل.
تأكد أنه الشخص نفسه
يمكن لأي أحد أن يستخدم أي اسم. قارنوا رموزكم وجهًا لوجه، أو في مكالمة تعرف فيها الصوت، ثم ضع علامة «موثّق» على جهة الاتصال. إذا نبّهك التطبيق إلى أن مفاتيح جهة اتصال موثّقة قد تغيّرت، فاسألها بطريقة أخرى قبل أن تكتب أي شيء حساس.
اقفل التطبيق
عيّن كلمة مرور للتطبيق واجعلها تُطلب فور إغلاقه. رمز PIN للطوارئ يُكتب بدل كلمة المرور يمحو كل شيء. يمكن أن تبدو الأيقونة كآلة حاسبة أو ملاحظات أو طقس، فيعمل التطبيق كذلك ولا يفتح محادثاتك إلا برمزك.
إذا كان هاتفك معرّضًا للأخذ
استخدم الرسائل المختفية في المحادثات المهمة، واحذف ما لم تعد تحتاجه. أضف مربع «قفل سريع» إلى الإعدادات السريعة لإغلاق التطبيق بلمسة واحدة. إذا كنت قد تُجبر على فتح التطبيق، فإن ملفًا شخصيًا بديلًا بجهات اتصال غير مثيرة للريبة يُفتح بكلمة مرور ثانية. إذا كنت قد لا تستعيد هاتفك، فاختر المحو بعد أيام دون فتح التطبيق.
الصور والفيديو والصوت
يُزال المكان والجهاز والتواريخ من الصور ومعظم مقاطع الفيديو قبل الإرسال، لكن ما تُظهره قد يكشفك: وجوه، لافتات شوارع، نوافذ، أزياء رسمية. غطِّ ما لا حاجة إليه. الصوت المُغيَّر يصعّب على الغرباء التعرف عليك، لكن ليس على خبير، وتبقى كلماتك وطريقة كلامك.
ألّا يُعرف مكانك
لا يكشف Tor ولا I2P مكانك. الاتصالات المباشرة تُظهر عنوانك على الإنترنت لجهة الاتصال، وهي معطّلة حتى تسمح بها لشخص بعينه: لا تسمح بها أبدًا لمن لا تثق به ثقة تامة. يُظهر Wi-Fi والبلوتوث لمن هم قريبون أن أحدًا يستخدم التطبيق، فلا تشغّلهما إلا عند الحاجة.
عندما يخضع الإنترنت للرقابة
إذا لم يتصل Tor، فاختر الجسور التلقائية أو Snowflake من إعدادات الجسور، وافتح فحص الاتصال. ودون إنترنت، يمكن لجهات الاتصال القريبة أن تراسلك عبر Wi-Fi أو البلوتوث، ويمكن تمرير التطبيق والجسور العاملة من هاتف إلى هاتف.
احصل على التطبيق بأمان
ثبّته فقط من الموقع الرسمي أو من GitHub أو من شخص تثق به، وقارن بصمة الشهادة المعروضة في «مشاركة التطبيق». قد تكون نسخة من مكان آخر معدّلة. احمِ النسخ الاحتياطية بكلمة مرور قوية، ولا تحتفظ بها على الهاتف نفسه.
هاتفك
حدّث Android باستمرار، واستخدم قفل الشاشة، ولا تثبّت تطبيقات لا تحتاجها. التطبيقات التي يمكنها قراءة الشاشة، مثل لوحات مفاتيح من صانعين مجهولين أو أدوات تسهيل الاستخدام، يمكنها قراءة رسائلك أيضًا.
البيانات والتنزيلات
إرسال الصور والفيديو والصوت
عادي
صور حتى 1600 بكسل، وفيديو بدقة 480p، وصوت واضح. يكفي تمامًا لشاشة هاتف.
الأصلي
الصور والفيديو كما هي، فقط دون التفاصيل المخفية. يستهلك أكثر البيانات.
تُرسل أصغر، بالحجم المختار أعلاه.
يُصغَّر أولًا، وقد يستغرق ذلك دقيقة. أبقِ المحادثة مفتوحة في الأثناء.
إرسال الأصلي
تعذّر تصغير الفيديو
لم يتمكن هذا الهاتف من ترميزه من جديد. يمكن إرساله كما هو، ودائمًا دون التفاصيل المخفية، لكنه يستهلك بيانات أكثر.
صورة
فيديو
الصوت مفعّل
الصوت مكتوم
بدء التسجيل
إيقاف التسجيل
إرسال هذا الفيديو؟
سُجّل في التطبيق ولم يُحفظ في المعرض أبدًا. يُزال المكان والجهاز والتواريخ قبل الإرسال.
تغطية الوجوه في الفيديو
جارٍ البحث عن الوجوه… %1$d%%
وُجدت وجوه في %1$d من %2$d لحظة. قد تفوت الوجوه الجانبية أو المُدارة أو البعيدة: حدّدها يدويًا.
لم يُعثر على وجوه. قد تفوت الوجوه الجانبية أو المُدارة أو البعيدة: حدّدها يدويًا.
اسحب المؤشر لتتحقق من أي لحظة كما ستُرسل. اسحب لتغطية منطقة في الفيديو كله؛ انقر على إطار لإزالته.
تمويه كل شيء عدا منطقة واحدة
اسحب فوق المنطقة التي تبقى واضحة. يُموَّه كل ما سواها، وتبقى الوجوه فيها مغطاة.
الأصغر
صور حتى 800 بكسل، وفيديو بدقة 240p و12 إطارًا في الثانية، وصوت بأدنى جودة، للاتصالات البطيئة أو المحجوبة أو المكلفة. على بيانات الجوال لا يُنزَّل شيء دون سؤال.
نحو %1$s
اتصال
تحتاج المكالمات إلى الميكروفون. يمكنك السماح به من إعدادات أندرويد للتطبيق.
جارٍ الاتصال…
يرنّ…
مكالمة واردة
ردّ
رفض
إنهاء
كتم
مكبّر الصوت
عبر %1$s
شبكة Wi-Fi المحلية
الإنترنت
انتهت المكالمة
مرفوضة
مشغول
لا رد
غير متاح الآن
انقطع الاتصال
مكالمة فائتة
المكالمات
مكالمة جارية
مكالمة جارية
يظهر المتصل داخل التطبيق.
الصوت: %1$s
مكالمة صادرة
أُلغيت
ما يراه الطرف الآخر
جارٍ البحث عن الوجوه…
بدون الكاميرا، يسمعك الطرف الآخر فقط.
تشغيل الكاميرا
إيقاف الكاميرا
تبديل الكاميرا
الوجوه: %1$s
تمويه كل شيء عدا الوسط
قد تفوت الوجوه المائلة أو البعيدة. صورتك في الزاوية هي بالضبط ما يُرسل.
بلا تغطية
إضافة ملف أو صورة
الكاميرا
تبديل'''
T['fa']='''بازگشت
داده‌های شما باز نمی‌شود
حافظهٔ رمزگذاری‌شدهٔ این دستگاه خوانده نشد. چیزی پاک یا بازنویسی نشده است.
به Onion Messenger خوش آمدید
پیام‌ها مستقیماً میان دستگاه‌ها جابه‌جا می‌شوند. نه حسابی هست و نه سروری. نامی را که مخاطبانتان می‌بینند انتخاب کنید.
این نسخهٔ بتای آزمایشی است و ممیزی امنیتی مستقل نشده است. اگر امنیت شما به محرمانگی وابسته است، به آن تکیه نکنید.
نام شما
ساخت نمایه
Wi-Fi
بلوتوث
IP مستقیم
خاموش
در حال اتصال: %1$d%%
بدون شبکه
روشن
بلوتوث را روشن کنید و اجازهٔ دسترسی بدهید
در این دستگاه پشتیبانی نمی‌شود
خطا: %1$s
شما آفلاین هستید
اتصال
قطع اتصال
همهٔ اتصال‌ها در تنظیمات خاموش هستند
تنظیمات
هنوز مخاطبی ندارید
کد خود را هم‌رسانی کنید یا کد کس دیگری را بیفزایید. پس از پذیرفته شدن درخواست می‌توانید به هم پیام بدهید.
کد من
افزودن مخاطب
هنوز پیامی نیست
شما: %1$s
بگذارید مخاطبتان این کد را اسکن کند، یا آن را از راهی که هر دو به آن اعتماد دارید بفرستید.
هنوز نشانی ندارید. تا وقتی Tor یا I2P برای نخستین بار متصل نشود، این کد فقط از نزدیک و با Wi-Fi یا بلوتوث کار می‌کند.
کد QR حاوی کد مخاطب شما
نشانی شما
اثر انگشت کلیدها
رونوشت
هم‌رسانی
کد مخاطب Onion Messenger
گنجاندن نشانی IP من
هر کس این کد را ببیند نشانی IP شما را خواهد دانست.
اسکن کد QR
دوربین را رو به کد مخاطبتان بگیرید
کد مخاطب
این کد مخاطب معتبر نیست
این کد خودتان است
این مخاطب فقط از اتصال‌هایی استفاده می‌کند که این نسخه پشتیبانی نمی‌کند
اگر این کد مستقیماً از صفحهٔ مخاطبتان نیامده است، اثر انگشت را با او مقایسه کنید.
پیام
ارسال
در انتظار
تحویل شد
به %1$s سلام کنید
اکنون نمی‌توان به %1$s دسترسی یافت. پیام‌های در انتظار خودکار فرستاده می‌شوند.
%1$s پیام‌های شما را نپذیرفته است. آیا کد شما را افزوده است؟
کلیدهای یافت‌شده در این نشانی متعلق به %1$s نیست. چیزی فرستاده نشد. از او کد تازه بخواهید.
این پیام بیش از حد طولانی است
جزئیات مخاطب
نشانی‌ها
هیچ نشانی شناخته‌شده‌ای نیست
اجازهٔ اتصال مستقیم
سریع‌تر از Tor است، اما شما و %1$s نشانی IP یکدیگر را می‌بینید. هر دو باید اجازه بدهید.
اتصال‌ها
پنهان می‌کند کجا هستید و با چه کسی گفت‌وگو می‌کنید. توصیه می‌شود.
مخاطبان را در همان شبکه پیدا می‌کند، حتی بدون اینترنت. دیگران در شبکه می‌توانند ببینند که از این برنامه استفاده می‌کنید.
مخاطبان را در فاصلهٔ چند متری پیدا می‌کند، حتی بدون اینترنت. افراد نزدیک می‌توانند ببینند کسی از این برنامه استفاده می‌کند.
بدون Tor و از راه اینترنت، فقط با مخاطبانی که اجازه دهید وصل می‌شود. آن‌ها و گردانندگان شبکه می‌توانند نشانی IP شما را ببینند.
درگاه
نشانی عمومی (اختیاری)
اگر مسیریاب شما درگاه %1$s را به این دستگاه هدایت می‌کند، این را پر کنید.
ذخیره
پل Tor
اگر Tor در محل شما مسدود است از پل استفاده کنید.
بدون پل
obfs4 داخلی
Snowflake داخلی
پل‌های خودم
پل‌ها، هر کدام در یک خط
آن‌ها را از bridges.torproject.org یا از @GetBridgesBot در تلگرام بگیرید.
این پل معتبر نیست
زبان
پیش‌فرض سیستم
Onion Messenger در حال اجراست
مخاطبانتان می‌توانند به شما دسترسی یابند
اتصال
تا وقتی مخاطبانتان می‌توانند به شما دسترسی یابند نمایش داده می‌شود
گفت‌وگوها
نمایه
تصویر، کلیدها و پشتیبان
انتخاب تصویر
حذف
مخاطبانتان این تصویر را می‌بینند. رمزگذاری‌شده برایشان فرستاده می‌شود.
مخاطبانتان این نام را می‌بینند. رمزگذاری‌شده برایشان فرستاده می‌شود.
اجرا در پس‌زمینه
پیام‌ها مستقیم از تلفن دیگر می‌رسند، پس این برنامه باید در دسترس بماند. ممکن است Android برای صرفه‌جویی در باتری آن را به خواب ببرد و آن‌گاه پیام‌ها دیر می‌رسند یا اصلاً نمی‌رسند. فعال ماندن کمی باتری بیشتری مصرف می‌کند.
برنامه می‌تواند فعال بماند
ممکن است Android برنامه را به خواب ببرد
اجازهٔ فعال ماندن
در تلفن‌های Samsung
Samsung نیز برنامه‌ها را طبق قواعد خودش به خواب می‌برد. در تنظیمات باتری، محدودیت‌های استفاده در پس‌زمینه را باز کنید و Onion Messenger را به برنامه‌هایی که هرگز به خواب نمی‌روند اضافه کنید.
باز کردن تنظیمات باتری
ادامه
پشتیبان
برون‌بری یا درون‌ریزی نمایه
برون‌بری نمایه
کلیدها، نام، تصویر، مخاطبان، تنظیمات و نشانی‌های Tor و I2P شما را در یک پروندهٔ رمزگذاری‌شده ذخیره می‌کند. هر کس پرونده و گذرواژه را داشته باشد می‌تواند آن را بخواند و خود را جای شما جا بزند.
درون‌ریزی نمایه
پرونده‌ای را که با «برون‌بری نمایه» ساخته شده باز می‌کند و جایگزین نمایهٔ این دستگاه می‌شود.
انتخاب پرونده
گذرواژه
دست‌کم %1$s نویسه. اگر فراموشش کنید بازیابی نمی‌شود.
تکرار گذرواژه
گذرواژه‌ها یکسان نیستند
گنجاندن پیام‌ها
برای ذخیرهٔ فقط نمایه و مخاطبان، خاموش کنید. پرونده‌ها هرگز گنجانده نمی‌شوند.
نمایه برون‌بری شد
گذرواژه نادرست است یا پرونده آسیب دیده است
این یک پشتیبان قابل استفادهٔ Onion Messenger نیست
پرونده خوانده یا ذخیره نشد
هر نمایه را در هر زمان فقط روی یک دستگاه به کار ببرید. اگر دو دستگاه آنلاین باشند، پیام‌ها فقط به یکی می‌رسند.
این نمایه جایگزین شود؟
اگر نمایه، مخاطبان و پیام‌های کنونی این دستگاه را برون‌بری نکرده باشید، از دست می‌روند.
جایگزینی
لغو
مانند Tor پنهان می‌کند با چه کسی گفتگو می‌کنید. اتصال ممکن است چند دقیقه طول بکشد و باتری بیشتری مصرف می‌کند. اگر Tor کار نکند، راه دوم مفیدی است.
نمایش نام‌ها و پیام‌ها در اعلان‌ها
اگر خاموش باشد، اعلان‌ها فقط می‌گویند پیامی رسیده است. اگر روشن باشد، شاید برنامه‌های دیگر و تاریخچهٔ اعلان‌ها بتوانند آن‌ها را بخوانند.
پیام تازه
پیام‌ها
تغییر نام
این نام را فقط شما می‌بینید. برای بازگشت به «%1$s» آن را خالی بگذارید.
نام
نامی که خودش برگزیده: %1$s
حذف مخاطب
%1$s حذف شود؟
این مخاطب و همهٔ پیام‌های میان شما از این دستگاه پاک می‌شوند و این کار بازگشت‌پذیر نیست. به او خبر داده نمی‌شود. برای پیام دادن دوباره باید درخواست تازه‌ای بفرستد.
فضای خالی کافی روی این دستگاه برای پرونده‌های %1$s نیست.
فرستادن پرونده
این پرونده فرستاده شود؟
مکان، زمان، دستگاه و دیگر جزئیات پنهان پیش از فرستادن از تصویر پاک می‌شوند.
پرونده درست همان‌گونه که هست فرستاده می‌شود. سندها و ویدیوها می‌توانند جزئیات پنهانی مانند نام شما یا یک مکان داشته باشند.
در حال آماده‌سازی پرونده…
اندازهٔ پرونده حداکثر %1$s
هنوز بارگیری نشده
%1$s از %2$s
دیگر در دسترس نیست
بارگیری
باز کردن
ذخیرهٔ رونوشت
پرونده در اینجا رمزنگاری شده است. رونوشت ذخیره‌شده رمزنگاری ندارد و برنامه‌ای که پرونده را با آن باز می‌کنید ممکن است آن را نگه دارد.
حذف پرونده
این پرونده از %1$s است. فقط اگر منتظرش بودید آن را باز کنید: پرونده‌ها ممکن است زیان‌بار باشند، حتی از سوی افراد مورد اعتماد.
هیچ برنامه‌ای روی این دستگاه نمی‌تواند این پرونده را باز کند
بارگیری خودکار
پرونده‌های بزرگ‌تر تا وقتی «بارگیری» را بزنید منتظر می‌مانند.
هرگز
تا %1$s
درخواست‌های تماس
کسانی که کد شما را دارند می‌توانند درخواست افزودن بدهند. تا نپذیرید چیزی نمی‌فهمند.
درخواستی نیست
اجازهٔ درخواست به هر کسی که کد مرا دارد
اگر خاموش باشد، فقط کسانی که دعوت‌نامه دارند می‌توانند درخواست بدهند.
درخواست تماس تازه
پذیرفتن
رد کردن
رد کردن همه
مسدود کردن
شما از پیش مخاطبی به نام %1$s دارید. این درخواست با کلیدهای دیگری آمده است، پس شاید از کس دیگری باشد.
درخواست شما در راه است. پیام‌ها به %1$s تا پذیرفته شدن آن منتظر می‌مانند.
پیام همراه درخواست (اختیاری)
دعوت‌شده
تأییدنشده
تأییدشده
پرونده‌ها و تصویرهای مخاطبان تأییدنشده هرگز بی‌درخواست شما بارگیری یا نمایش داده نمی‌شوند.
مراقب باشید: کلیدهای دیگری برای %1$s پیدا شده است. پیش از اعتماد، این مخاطب را دوباره تأیید کنید.
دعوت‌نامه‌ها
کدی که تا ۲۴ ساعت و تنها برای یک درخواست کار می‌کند. پذیرفتن آن همچنان با شماست.
دعوت‌نامهٔ تازه
معتبر تا %1$s
باطل کردن
این دعوت‌نامه دیگر معتبر نیست
مسدودشده‌ها
رفع مسدودیت
تأیید مخاطب
این شماره را رو‌در‌رو یا در تماس تلفنی با شمارهٔ روی تلفن %1$s مقایسه کنید. اگر یکسان باشند، کسی میان شما قرار نگرفته است.
شمارهٔ ایمنی
به‌جای آن کد او را اسکن کنید
نشان‌گذاری به‌عنوان تأییدشده
برداشتن تأیید
کنار هم هستیم
این کد را از تلفن خود او اسکن کردم. مخاطب تأییدشده نشان‌گذاری می‌شود.
خودکار (توصیه می‌شود)
برنامه از پروژهٔ Tor می‌پرسد کدام پل‌ها در کشور شما کار می‌کنند و اگر یکی وصل نشد نوع دیگری را امتحان می‌کند. این درخواست شبیه بازدید از یک وب‌سایت معمولی است. پروژهٔ Tor و شبکه‌ای که آن را می‌رساند نشانی IP شما را می‌بینند، اما هرگز پیام‌هایتان را نمی‌بینند.
یافتن خودکار پل
Tor نمی‌تواند وصل شود
شاید Tor در محل شما مسدود باشد. پل می‌تواند از مسدودسازی عبور کند.
در حال امتحان پل‌های دیگر. ممکن است چند دقیقه طول بکشد. می‌توانید خودتان هم پلی انتخاب کنید.
شاید این پل در محل شما مسدود باشد. پل‌های خودکار یا نوع دیگری را امتحان کنید.
رمز عبور خود را وارد کنید
باز کردن قفل
رمز عبور نادرست است
تلاش‌های زیادی انجام شد. پس از %1$d ثانیه دوباره امتحان کنید.
قفل و حریم خصوصی
رمز عبور فعال است
بدون رمز عبور
رمز عبور برنامه
هنگام باز کردن برنامه و پس از مدتی در پس‌زمینه پرسیده می‌شود. بدون آن، نمایه، مخاطبان، پیام‌ها و پرونده‌های شما رمزگشایی نمی‌شوند، حتی از روی نسخه‌ای از حافظهٔ تلفن. اگر فراموشش کنید همه‌چیز از دست می‌رود: هیچ‌کس نمی‌تواند آن را بازیابی کند.
تعیین رمز عبور
تغییر رمز عبور
حذف رمز عبور
رمز عبور فعلی
رمز عبور جدید
رمز عبور باید با PIN اضطراری فرق داشته باشد
زمان پرسیدن رمز عبور
بلافاصله پس از بستن برنامه
پس از %1$d دقیقه در پس‌زمینه
همین حالا قفل کن
برنامه را می‌بندد و کلید را فراموش می‌کند. تا رمز عبور دوباره وارد نشود، چیزی خوانده نمی‌شود و پیامی نمی‌رسد.
PIN اضطراری
وارد کردن این PIN به‌جای رمز عبور، همه‌چیز را در برنامه فوراً پاک می‌کند: نمایه، مخاطبان، پیام‌ها و پرونده‌ها. پس از آن برنامه تازه نصب‌شده به نظر می‌رسد. این کار برگشت‌پذیر نیست و به مخاطبان شما خبر داده نمی‌شود.
تعیین PIN اضطراری
تغییر PIN اضطراری
حذف PIN اضطراری
PIN اضطراری
تکرار PIN
PIN باید با رمز عبور فرق داشته باشد
جلوگیری از نماگرفت
محتوای برنامه را در فهرست برنامه‌های اخیر هم پنهان می‌کند.
نماد برنامه
ظاهر برنامه در صفحهٔ اصلی. تا وقتی برنامه پنهان‌شده است، اعلان‌ها نام یا متنی نشان نمی‌دهند. تنظیمات تلفن همچنان نام واقعی را نشان می‌دهد.
ماشین‌حساب
یادداشت‌ها
آب‌وهوا
برای دیدن موارد تازه باز کنید
در پس‌زمینه در حال اجرا
برنامهٔ %1$s یک نشست امن تازه آغاز کرد. این پس از نصب دوبارهٔ برنامه، انتقال به تلفنی دیگر یا بازیابی از پشتیبان رخ می‌دهد. اگر %1$s هیچ‌کدام از این کارها را نکرده، شاید کس دیگری کلیدهایش را دارد: از راه دیگری از او بپرسید.
باشه
پیام‌های ناپدیدشونده
پیام‌های تازهٔ این گفتگو پس از زمان انتخاب‌شده از هر دو تلفن پاک می‌شوند: پیام‌های فرستاده از لحظهٔ ارسال، و پیام‌های دریافتی پس از دیده‌شدن. به %1$s اطلاع داده می‌شود و او هم می‌تواند آن را تغییر دهد. هیچ چیز مانع نمی‌شود که کسی پیش از آن از پیام عکس بگیرد.
خاموش
%1$d دقیقه
۱ ساعت
۱ روز
۱ هفته
پیام‌ها پس از %1$s ناپدید می‌شوند
پنهان کردن این گفتگو
گفتگو از فهرست بیرون می‌رود و اعلان‌هایش نه نام نشان می‌دهند و نه متن. برای دیدن دوباره، همان کد را در تنظیمات، قفل و حریم خصوصی، گفتگوهای پنهان وارد کنید. کد فراموش‌شده بازیابی نمی‌شود.
کد
تکرار کد
پنهان کردن
نمایش دوبارهٔ این گفتگو در فهرست
گفتگوهای پنهان
کدی وارد کنید تا گفتگوهای پنهان‌شده با آن نمایش داده شوند، تا وقتی یک دقیقه از برنامه بیرون بروید. برنامه هرگز نمی‌گوید که کد درست است یا نه.
نمایش
گفتگوهای پنهان نمایش داده می‌شوند
پنهان کردن دوباره
ایموجی
صفحه‌کلید
اشتراک‌گذاری برنامه
دادن برنامه به کسی، حتی بدون اینترنت
بدون اینترنت
پروندهٔ نصب خود این برنامه، %1$s، را با Quick Share، بلوتوث، یک گفتگو یا هر راه دیگری که تلفنتان دارد می‌فرستد. چیزی از ما نمی‌گذرد، پس جایی که وب‌سایت مسدود است هم کار می‌کند.
فرستادن پروندهٔ نصب
برای کسی که آن را می‌گیرد
پرونده را باز کنید و وقتی اندروید پرسید، اجازهٔ نصب بدهید. فقط از کسی بپذیرید که به او اعتماد دارید: پروندهٔ دست‌کاری‌شده می‌تواند از شما جاسوسی کند. اگر ممکن است، این عددها را با صفحهٔ دانلود وب‌سایت یا تلفن فرستنده مقایسه کنید. اندروید به‌روزرسانی‌هایی را که با گواهی دیگری امضا شده‌اند رد می‌کند.
گواهی امضا، SHA-256
پروندهٔ نصب %1$s، SHA-256
در حال محاسبه…
با اینترنت
فرد دیگر این کد را اسکن می‌کند یا پیوند را باز می‌کند و برنامه را از وب‌سایت می‌گیرد.
پیوند
پیش از فرستادن، مکان، دستگاه، تاریخ‌ها و دیگر جزئیات پنهان از ویدیو پاک می‌شوند. تصویر و صدا تغییر نمی‌کنند.
جزئیات پنهان پاک نشد
برنامه نتوانست این ویدیو را آن‌قدر بفهمد که مکان، دستگاه و تاریخ‌ها را پاک کند. ممکن است هنوز در آن باشند. فقط وقتی بفرستید که کسی را به خطر نیندازد.
فرستادن همان‌طور که هست
پاک کردن پس از رمزهای اشتباه
پس از این تعداد رمز اشتباه پشت سر هم، همه‌چیز در برنامه پاک می‌شود، مانند پین اضطراری. صفحهٔ قفل این را نمی‌گوید و اشتباه تایپی هم شمرده می‌شود.
پس از %1$d رمز اشتباه
هرگز
پل‌هایتان را بدهید
جایی که Tor مسدود است، پل‌هایی که برای شما کار می‌کنند شاید برای دوستتان هم کار کنند. فقط به کسانی بدهید که به آن‌ها اعتماد دارید: هر که آن‌ها را داشته باشد می‌تواند گزارششان کند تا مسدود شوند.
وقتی Tor از راه پل وصل شد، اینجا نمایش داده می‌شوند.
کد QR پل‌ها
%1$d پل در حال استفاده
فرستادن به یک مخاطب
به %1$s فرستاده شد
استفاده از این پل‌ها
Tor با این پل‌ها به جای انتخاب فعلی شما دوباره راه می‌افتد. فقط اگر به فرستنده اعتماد دارید از آن‌ها استفاده کنید: پل می‌بیند که از Tor استفاده می‌کنید، اما نه این‌که چه می‌کنید.
استفاده
اسکن کد QR پل‌ها
نسخه‌های جدید
روشن
نسخهٔ %1$s آمده است
این نسخهٔ %1$s است. برنامه خودش به‌روز نمی‌شود: نسخه‌های جدید مثل بار اول دستی نصب می‌شوند.
جست‌وجوی نسخه‌های جدید
روزی یک بار، برنامه از راه Tor از GitHub می‌پرسد چه نسخه‌هایی منتشر شده است. GitHub یک کاربر Tor را می‌بیند، نه شما را. چیزی دانلود نمی‌شود.
هنوز جست‌وجو نشده: در انتظار Tor.
آخرین جست‌وجو %1$s
آن را از وب‌سایت یا GitHub دانلود کنید، یا از کسی که دارد بخواهید. پیش از نصب، پرونده و گواهی را با این عددها مقایسه کنید. روی همین نسخه نصب می‌شود و داده‌هایتان می‌ماند.
یادداشت‌های انتشار گواهی امضای دیگری را نام می‌برند. این نسخه را نصب نکنید: شاید از ما نباشد. اندروید هم به‌هرحال آن را به‌عنوان به‌روزرسانی نمی‌پذیرد.
صفحهٔ دانلود
یادداشت‌های انتشار
گرفتن عکس در برنامه
گرفتن عکس
تعویض دوربین
عکسی که فرستاده می‌شود
پوشاندن چهره‌ها
در حال یافتن چهره‌ها…
چهره‌ای پیدا نشد. چهره‌های نیم‌رخ یا دور ممکن است از قلم بیفتند.
چهره‌های پوشانده: %1$d. چهره‌های نیم‌رخ یا دور ممکن است از قلم بیفتند.
برای پوشاندن هر چیز دیگر روی آن بکشید؛ برای برداشتن پوشش روی کادر ضربه بزنید. عکس همان‌طور که می‌بینید، بدون جزئیات پنهان، فرستاده می‌شود و در گالری ذخیره نمی‌شود.
محو
سیاه
قفل سریع
همه‌چیز در برنامه همین حالا پاک شود؟ این کار برگشت‌پذیر نیست.
پاک کردن
برنامهٔ اضطراری وصل شود؟
%1$s اجازه می‌خواهد کار اضطراری انتخاب‌شده در تنظیمات این برنامه را اجرا کند. برنامه‌های دیگر فقط می‌توانند آن را ببندند و قفل کنند.
وصل کردن
دکمهٔ اضطراری
کاشی «قفل سریع» را به تنظیمات سریع اضافه کنید، یا یک برنامهٔ اضطراری مثل Ripple را وصل کنید. هر کدام بی‌درنگ و بدون باز کردن برنامه این کار را می‌کند:
بستن و قفل کردن
بستن، قفل کردن و پنهان کردن به شکل ماشین‌حساب، اگر هنوز پنهان نشده
پاک کردن همه‌چیز (کاشی اول می‌پرسد)
بدون گذرواژهٔ برنامه، بستن چیزی را قفل نمی‌کند.
هیچ برنامهٔ اضطراری وصل نیست. برنامهٔ اضطراری از تنظیمات خودش وصل می‌شود.
برنامهٔ اضطراری وصل‌شده: %1$s
قطع اتصال
اگر برنامه باز نشود
اگر این تعداد روز برنامه را باز نکنید، می‌تواند پیامی را که حالا می‌نویسید بفرستد و همه‌چیز را پاک کند. یک روز قبل، اعلانی یادآوری می‌کند. باز کردن نمایهٔ پوششی حساب نمی‌شود.
هرگز
پس از %1$d روز
سپس پاک کردن همه‌چیز
یک روز پس از پیام، یا بی‌درنگ اگر پیامی نباشد. پاک کردن حتی وقتی برنامه قفل است کار می‌کند؛ پیام فقط وقتی فرستاده می‌شود که نمایهٔ شما باز بوده، بدون گذرواژه یا پس از باز کردن قفل.
پیام برای فرستادن
به مخاطبانی که انتخاب می‌کنید فرستاده می‌شود، به محض آنلاین شدن برنامه.
پیام
هنوز مخاطبی نیست.
حذف پیام
یادآوری‌ها
وقت آن است که برنامه را دوباره باز کنید.
نمایهٔ پوششی
نمایهٔ دوم و جداگانه با نام، نشانی و مخاطبان خودش، برای وقتی که مجبورتان می‌کنند برنامه را باز کنید. گذرواژهٔ پوششی، اگر به جای گذرواژهٔ خودتان وارد شود، آن را باز می‌کند و در آن این تنظیمات گذرواژه و پاک‌سازی دیده نمی‌شود. تا وقتی باز است، چیزی برای نمایهٔ واقعی شما نمی‌رسد. کسی که این برنامه را می‌شناسد ممکن است حدس بزند نمایهٔ پوششی وجود دارد.
ساختن نمایهٔ پوششی
ساختن یکی تازه
حذف نمایهٔ پوششی
گذرواژهٔ پوششی
باید با گذرواژهٔ شما و پین اضطراری فرق داشته باشد
با گذرواژهٔ برنامه، برنامهٔ پنهان‌شده به شکل ماشین‌حساب، یادداشت یا آب‌وهوای واقعاً کارا باز می‌شود. برای رسیدن به گفتگوها: در ماشین‌حساب گذرواژه را به شکل عدد وارد کنید و = را بزنید (برای گذرواژهٔ حرف‌دار = را نگه دارید)؛ در یادداشت‌ها آن را جستجو کنید؛ در آب‌وهوا نام شهر را نگه دارید و آن را به‌عنوان شهر وارد کنید. پین اضطراری و گذرواژهٔ پوششی هم آنجا کار می‌کنند. کد نادرست چیزی نشان نمی‌دهد.
خطا
تمام
حذف
عنوان
یادداشت
جستجو در یادداشت‌ها
یادداشتی نیست
یادداشتی پیدا نشد
یادداشت تازه
آفتابی
نیمه‌ابری
ابری
باران
رگبار
انتخاب شهر
آفلاین · آخرین به‌روزرسانی %1$s
شهر
تنظیم
بالا یک گذرواژه برای برنامه بگذارید تا برنامهٔ پنهان‌شده به شکل ماشین‌حساب، یادداشت یا آب‌وهوای کارا باز شود، نه مستقیم در گفتگوهایتان.
پیام صوتی
انتخاب کنید صدایتان چگونه شنیده شود. پیش از ارسال روی همین گوشی تغییر می‌کند و فقط صدای تغییریافته فرستاده می‌شود.
صدای خودم
زن
مرد
کودک
بم
ربات
شناختن شما را برای کسانی که شما را نمی‌شناسند دشوار می‌کند. در برابر کارشناس نه: تغییر زیر و بمی تا حدی برگشت‌پذیر است و لهجه، شیوهٔ گفتار و کلمات شما می‌ماند. ربات بیشترین تغییر را می‌دهد.
صدای واقعی شما فرستاده می‌شود. هر کس آن را بشناسد یا ضبطی از آن داشته باشد، می‌تواند شما را بشناسد.
ضبط
توقف
در حال ضبط %1$d:%2$02d
در حال تغییر صدا…
گوش دادن
ضبط دوباره
استفاده از میکروفون یا تغییر صدا ممکن نشد.
پخش
پخش ممکن نیست
پاسخ
شما
پاسخ نده
حذف در این گوشی
حذف برای همه
برای همه حذف شود؟
پیام اینجا حذف می‌شود و به محض دسترسی به طرف مقابل، از گوشی او هم همراه با فایلش حذف می‌شود. آنچه او قبلاً خوانده، کپی یا ذخیره کرده نزد او می‌ماند و یک برنامهٔ تغییریافته ممکن است این درخواست را نادیده بگیرد.
کارهای پیام
یادداشت‌های شخصی
فقط برای شما. هرگز فرستاده نمی‌شود، رمزگذاری‌شده روی همین گوشی می‌ماند و فقط در پشتیبانی‌ای که پیام‌ها را دارد ذخیره می‌شود.
یک یادداشت بنویسید
افزودن یادداشت
ایموجی
صرفه‌جویی در داده
عکس تا ۱۰۲۴ پیکسل، ویدیو با کیفیت 360p و ۱۵ فریم در ثانیه، صدا با کیفیت کمتر. روی دادهٔ همراه، بدون پرسیدن چیزی بارگیری نمی‌شود.
بررسی اتصال
چه چیزی ممکن است مانع باشد
آنچه معمولاً جلوی پیام‌ها را می‌گیرد بررسی می‌کند و فقط از چیزهایی استفاده می‌کند که اندروید و برنامه از قبل می‌دانند. برای بررسی چیزی فرستاده نمی‌شود.
این گوشی
شبکه‌ای نیست
Wi-Fi یا دادهٔ همراه را روشن کنید. اگر بلوتوث روشن باشد، مخاطبان نزدیک همچنان در دسترس‌اند.
به %1$s وصل است، اما بدون اینترنت
اندروید نتوانست روی این شبکه به اینترنت برسد. شاید صفحهٔ ورود، مثل هتل‌ها و کافه‌ها، یا مسدودسازی مانع باشد. مرورگری باز کنید تا ببینید، یا شبکهٔ دیگری را امتحان کنید.
اینترنت از طریق %1$s
صرفه‌جویی دادهٔ اندروید برنامه را در پس‌زمینه مسدود می‌کند
در این حالت پیام‌ها فقط وقتی برنامه باز است می‌رسند. در تنظیمات اندروید، استفادهٔ بدون محدودیت از داده را برای Onion Messenger مجاز کنید.
بهینه‌سازی باتری ممکن است پیام‌ها را دیر کند
اندروید ممکن است برنامه را به خواب ببرد و پیام‌ها دیر برسند.
ساعت خودکار تنظیم شده: %1$s
ساعت دستی تنظیم شده: %1$s
اگر تاریخ یا ساعت بیش از حدود یک ساعت اشتباه باشد، Tor نمی‌تواند وصل شود. آن‌ها و منطقهٔ زمانی را بررسی کنید یا روی خودکار بگذارید.
Tor مدت زیادی است تلاش می‌کند، شاید این‌جا مسدود باشد. یک پل را امتحان کنید.
Tor مدت زیادی است با %1$s تلاش می‌کند. نوع دیگری از پل را امتحان کنید.
هیچ اتصالی روشن نیست.
مخاطبان
اخیراً هیچ مخاطبی دور از دسترس نبوده است.
مخاطبان دور از دسترس: %1$d
شاید گوشی‌هایشان خاموش یا آفلاین باشد. پیام‌ها منتظر می‌مانند و به محض دسترسی فرستاده می‌شوند.
داده
مصرف برنامه از زمان روشن شدن گوشی: %1$s
صرفه‌جویی در داده روشن است: عکس‌ها، ویدیوها و پیام‌های صوتی کوچک‌تر فرستاده می‌شوند و روی دادهٔ همراه بدون پرسیدن چیزی بارگیری نمی‌شود.
صرفه‌جویی در داده خاموش است. می‌توان آن را در داده و بارگیری‌ها روشن کرد.
یک VPN
Wi-Fi
دادهٔ همراه
راهنمای امنیت
توصیه‌هایی برای در امان ماندن
توصیه‌های کوتاه برای در امان ماندن. بخشی از برنامه‌اند و بدون اینترنت هم خوانده می‌شوند.
از چه محافظت می‌کند و از چه نه
Onion Messenger آنچه می‌نویسید و این‌که به چه کسی می‌نویسید را از شبکه‌های میانی پنهان می‌کند و هیچ سروری ندارد که بتواند آن‌ها را تحویل دهد. از شما در برابر گوشی‌ای که از قبل جاسوس‌افزار دارد، کسی که صفحه‌تان را می‌بیند، یا کسی که به او می‌نویسید و می‌تواند هر چیزی را کپی یا عکس بگیرد، محافظت نمی‌کند. این نسخهٔ آزمایشی است که هیچ‌کس به‌طور مستقل آن را حسابرسی نکرده است.
مطمئن شوید واقعاً خودش است
هر کسی می‌تواند هر نامی به کار ببرد. کدهایتان را حضوری یا در تماسی که صدا را می‌شناسید مقایسه کنید و مخاطب را تأییدشده علامت بزنید. اگر برنامه هشدار داد که کلیدهای مخاطبی تأییدشده تغییر کرده، پیش از نوشتن چیزی حساس از راه دیگری از او بپرسید.
برنامه را قفل کنید
برای برنامه گذرواژه بگذارید و تنظیم کنید که به محض بسته شدن برنامه پرسیده شود. پین اضطراری که به جای گذرواژه وارد شود همه‌چیز را پاک می‌کند. نماد می‌تواند شبیه ماشین‌حساب، یادداشت یا آب‌وهوا باشد؛ برنامه همان‌طور کار می‌کند و گفتگوها را فقط با کد شما باز می‌کند.
اگر ممکن است گوشی‌تان گرفته شود
برای گفتگوهای مهم از پیام‌های ناپدیدشونده استفاده کنید و آنچه را دیگر لازم ندارید پاک کنید. کاشی قفل سریع را به تنظیمات سریع اضافه کنید تا برنامه را با یک لمس ببندید. اگر ممکن است مجبور به باز کردن برنامه شوید، نمایهٔ پوششی با مخاطبان بی‌خطر با گذرواژهٔ دوم باز می‌شود. اگر ممکن است گوشی‌تان را پس نگیرید، پاک کردن پس از چند روز باز نکردن برنامه را انتخاب کنید.
عکس، ویدیو و صدا
مکان، دستگاه و تاریخ‌ها پیش از ارسال از عکس‌ها و بیشتر ویدیوها حذف می‌شوند، اما آنچه نشان می‌دهند هنوز می‌تواند شما را لو بدهد: چهره‌ها، تابلوهای خیابان، پنجره‌ها، لباس‌های فرم. آنچه لازم نیست را بپوشانید. صدای تغییریافته شناختن شما را برای غریبه‌ها دشوار می‌کند، اما نه برای کارشناس، و کلمات و شیوهٔ گفتارتان می‌ماند.
پیدا نشدن مکانتان
Tor و I2P جای شما را فاش نمی‌کنند. اتصال‌های مستقیم نشانی اینترنتی شما را به مخاطب نشان می‌دهند و تا وقتی برای یک نفر اجازه ندهید خاموش‌اند: هرگز برای کسی که کاملاً به او اعتماد ندارید اجازه ندهید. Wi-Fi و بلوتوث به افراد نزدیک نشان می‌دهند که کسی از برنامه استفاده می‌کند؛ فقط هنگام نیاز روشنشان کنید.
وقتی اینترنت سانسور می‌شود
اگر Tor وصل نشد، در تنظیمات پل، پل‌های خودکار یا Snowflake را انتخاب کنید و بررسی اتصال را باز کنید. بدون اینترنت، مخاطبان نزدیک همچنان می‌توانند از طریق Wi-Fi یا بلوتوث پیام بدهند و برنامه و پل‌های کارآمد را می‌توان از گوشی به گوشی داد.
گرفتن امن برنامه
فقط از وب‌سایت رسمی، GitHub یا کسی که به او اعتماد دارید نصبش کنید و اثر انگشت گواهی نشان‌داده‌شده در «اشتراک‌گذاری برنامه» را مقایسه کنید. نسخه‌ای از جای دیگر ممکن است تغییر کرده باشد. پشتیبان‌ها را با گذرواژه‌ای قوی محافظت کنید و روی خود گوشی نگه ندارید.
گوشی شما
اندروید را به‌روز نگه دارید، از قفل صفحه استفاده کنید و برنامه‌هایی را که لازم ندارید نصب نکنید. برنامه‌هایی که می‌توانند صفحه را بخوانند، مانند صفحه‌کلیدهای سازندگان ناشناس یا ابزارهای دسترس‌پذیری، پیام‌های شما را هم می‌توانند بخوانند.
داده و بارگیری‌ها
فرستادن عکس، ویدیو و صدا
معمولی
عکس تا ۱۶۰۰ پیکسل، ویدیو با کیفیت 480p، صدای واضح. برای صفحهٔ گوشی کاملاً کافی است.
اصلی
عکس‌ها و ویدیوها همان‌طور که هستند، فقط بدون جزئیات پنهان. بیشترین داده را مصرف می‌کند.
کوچک‌تر و با اندازه‌ای که در بالا انتخاب شده فرستاده می‌شود.
اول کوچک می‌شود که ممکن است یک دقیقه طول بکشد. در این مدت گفتگو را باز نگه دارید.
فرستادن اصلی
ویدیو کوچک نشد
این گوشی نتوانست آن را دوباره رمزگذاری کند. می‌توان آن را همان‌طور که هست فرستاد، باز هم بدون جزئیات پنهان، اما دادهٔ بیشتری مصرف می‌کند.
عکس
ویدیو
با صدا
بی‌صدا
شروع ضبط
توقف ضبط
این ویدیو فرستاده شود؟
در برنامه ضبط شده و هرگز در گالری ذخیره نمی‌شود. مکان، دستگاه و تاریخ‌ها پیش از ارسال حذف می‌شوند.
پوشاندن چهره‌ها در ویدیو
در حال یافتن چهره‌ها… %1$d%%
چهره در %1$d لحظه از %2$d لحظه پیدا شد. چهره‌های نیم‌رخ، برگشته یا دور ممکن است جا بمانند: آن‌ها را دستی علامت بزنید.
چهره‌ای پیدا نشد. چهره‌های نیم‌رخ، برگشته یا دور ممکن است جا بمانند: آن‌ها را دستی علامت بزنید.
لغزنده را بکشید تا هر لحظه را همان‌طور که فرستاده می‌شود ببینید. برای پوشاندن یک ناحیه در کل ویدیو بکشید؛ برای برداشتن، روی کادر بزنید.
محو کردن همه‌چیز جز یک ناحیه
روی ناحیه‌ای که باید واضح بماند بکشید. باقی همه محو می‌شود و چهره‌های داخل آن همچنان پوشیده می‌مانند.
کوچک‌ترین
عکس‌ها تا ۸۰۰ پیکسل، ویدیو با کیفیت 240p و ۱۲ فریم در ثانیه، صدا با کمترین کیفیت، برای اتصال‌های کند، مسدود یا گران. با داده تلفن همراه، هیچ چیز بدون پرسش دانلود نمی‌شود.
حدود %1$s
تماس
تماس‌ها به میکروفون نیاز دارند. می‌توانید آن را در تنظیمات اندروید برای برنامه مجاز کنید.
در حال تماس…
در حال زنگ خوردن…
تماس ورودی
پاسخ
رد
قطع
بی‌صدا
بلندگو
از طریق %1$s
وای‌فای محلی
اینترنت
تماس تمام شد
رد شد
مشغول
پاسخی نیامد
اکنون در دسترس نیست
ارتباط قطع شد
تماس از دست رفته
تماس‌ها
تماس در جریان
تماس در جریان است
تماس‌گیرنده در برنامه نشان داده می‌شود.
صدا: %1$s
تماس خروجی
لغو شد
آنچه طرف مقابل می‌بیند
در حال یافتن چهره‌ها…
بدون دوربین، طرف مقابل فقط صدای شما را می‌شنود.
روشن کردن دوربین
خاموش کردن دوربین
تعویض دوربین
چهره‌ها: %1$s
تار کردن همه‌چیز جز وسط
چهره‌های رو برگردانده یا دور ممکن است دیده نشوند. تصویر شما در گوشه دقیقاً همان چیزی است که فرستاده می‌شود.
بدون پوشش
افزودن فایل یا عکس
دوربین
تعویض'''
import re
root=sys.argv[1]+'/app/src/main/res/'
ph=lambda s: sorted(re.findall(r'%\d\$[sd]|%%',s))
ref=T['en'].split('\n')
for l,t in T.items():
    v=t.split('\n'); assert len(v)==len(keys),(l,len(v),len(keys))
    for k,a,b in zip(keys,ref,v): assert ph(a)==ph(b),(l,k,a,b)
    d=root+('values' if l=='en' else 'values-'+l); os.makedirs(d,exist_ok=True)
    esc=lambda s:s.replace('&','&amp;').replace('<','&lt;').replace("'","\\'").replace('@','\\@',1) if s.startswith('@') else s.replace('&','&amp;').replace('<','&lt;').replace("'","\\'")
    with open(d+'/strings.xml','w') as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n')
        if l=='en': f.write('    <string name="app_name" translatable="false">Onion Messenger</string>\n    <string name="transport_tor" translatable="false">Tor</string>\n    <string name="transport_i2p" translatable="false">I2P</string>\n')
        for k,s in zip(keys,v): f.write(f'    <string name="{k}">{esc(s)}</string>\n')
        f.write('</resources>\n')
print('ok',len(keys),'strings x',len(T))
