package com.scouted444.snapback;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.telephony.SmsManager;
import android.text.format.DateFormat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** SnapBack's own Phonebook, Recent Calls and Messages, drawn in the launcher's style. */
public final class PhoneApps {
	private PhoneApps() {}

	static final Uri SMS = Uri.parse("content://sms");

	// ================================================================== data

	public static final class Contact {
		public final long id;
		public final String name;
		public final List<String[]> numbers = new ArrayList<>();   // {label, number}

		Contact(long id, String name) {
			this.id = id;
			this.name = name;
		}
	}

	public static List<Contact> contacts(Context c) {
		List<Contact> out = new ArrayList<>();
		Map<Long, Contact> byId = new LinkedHashMap<>();
		try (Cursor cur = c.getContentResolver().query(
				ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
				new String[]{ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
						ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
						ContactsContract.CommonDataKinds.Phone.NUMBER,
						ContactsContract.CommonDataKinds.Phone.TYPE,
						ContactsContract.CommonDataKinds.Phone.LABEL},
				null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE NOCASE ASC")) {
			if (cur == null) return out;
			while (cur.moveToNext()) {
				long id = cur.getLong(0);
				Contact ct = byId.get(id);
				if (ct == null) {
					String n = cur.getString(1);
					ct = new Contact(id, n == null || n.isEmpty() ? "(No name)" : n);
					byId.put(id, ct);
				}
				CharSequence lbl = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
						c.getResources(), cur.getInt(3), cur.getString(4));
				String num = cur.getString(2);
				if (num != null) ct.numbers.add(new String[]{lbl == null ? "Phone" : lbl.toString(), num});
			}
		} catch (Exception ignored) {
		}
		out.addAll(byId.values());
		return out;
	}

	/** Phone number -> contact name, matched on the last 9 digits. */
	public static Map<String, String> nameLookup(Context c, RazrActivity act) {
		Map<String, String> m = new HashMap<>();
		if (!act.hasPermission(Manifest.permission.READ_CONTACTS)) return m;
		for (Contact ct : contacts(c)) {
			for (String[] n : ct.numbers) m.put(key(n[1]), ct.name);
		}
		return m;
	}

	static String key(String number) {
		if (number == null) return "";
		StringBuilder d = new StringBuilder();
		for (int i = 0; i < number.length(); i++) {
			char ch = number.charAt(i);
			if (ch >= '0' && ch <= '9') d.append(ch);
		}
		return d.length() > 9 ? d.substring(d.length() - 9) : d.toString();
	}

	static String nameFor(Map<String, String> names, String number) {
		String n = names.get(key(number));
		return n != null ? n : (number == null || number.isEmpty() ? "Unknown" : number);
	}

	public static String when(Context c, long millis) {
		Calendar now = Calendar.getInstance(), then = Calendar.getInstance();
		then.setTimeInMillis(millis);
		boolean today = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
				&& now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR);
		String fmt = today ? (DateFormat.is24HourFormat(c) ? "HH:mm" : "h:mm a") : "MMM d";
		return DateFormat.format(fmt, millis).toString();
	}

	// ================================================================== calling & texting

	/** Places the call directly when allowed, otherwise opens the dialer with the number. */
	public static void call(RazrView host, String number) {
		Uri tel = Uri.parse("tel:" + Uri.encode(number));
		if (host.act.hasPermission(Manifest.permission.CALL_PHONE)) {
			Menus.launchAny(host, new Intent(Intent.ACTION_CALL, tel), new Intent(Intent.ACTION_DIAL, tel));
		} else {
			host.act.withPermissions(new String[]{Manifest.permission.CALL_PHONE},
					() -> Menus.launchAny(host, new Intent(Intent.ACTION_CALL, tel)));
		}
	}

	/** Opens the keypad text editor, then sends the message. */
	public static void compose(final RazrView host, final String number, final String name) {
		host.push(new TextInputScreen(host, "To: " + name, "", TextInputScreen.MODE_SENTENCE, 918, "Send",
				text -> send(host, number, text)));
	}

	public static void send(final RazrView host, final String number, final String text) {
		host.act.withPermissions(new String[]{Manifest.permission.SEND_SMS}, () -> {
			try {
				SmsManager sm = Build.VERSION.SDK_INT >= 31
						? host.act.getSystemService(SmsManager.class) : SmsManager.getDefault();
				ArrayList<String> parts = sm.divideMessage(text);
				if (parts.size() > 1) sm.sendMultipartTextMessage(number, null, parts, null, null);
				else sm.sendTextMessage(number, null, text, null, null);
				host.notice("Message sent");
			} catch (Exception e) {
				host.notice("Couldn't send");
			}
			// the phone saves sent texts a moment later; refresh the open conversation then
			host.postDelayed(host::refreshAll, 1500);
		});
	}

	// ================================================================== Phonebook

	public static void openPhonebook(final RazrView host) {
		host.act.withPermissions(new String[]{Manifest.permission.READ_CONTACTS},
				() -> host.push(phonebook(host, null)));
	}

	/**
	 * The contact list. With {@code pick} set, choosing a number hands it back
	 * (used by "Create Message") instead of opening the contact.
	 */
	static ListScreen phonebook(final RazrView host, final PickNumber pick) {
		return new ListScreen(host, pick == null ? "Phonebook" : "Send To", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			if (pick != null) {
				out.add(new ListScreen.Item("Enter number…", Icons.PHONE, () ->
						host.push(new TextInputScreen(host, "Number", "", TextInputScreen.MODE_NUMBER, 30, "OK",
								num -> pick.picked(num, num)))));
			}
			for (final Contact ct : contacts(host.act)) {
				if (ct.numbers.isEmpty()) continue;
				String sub = ct.numbers.size() == 1 ? ct.numbers.get(0)[1] : ct.numbers.size() + " numbers";
				out.add(new ListScreen.Item(ct.name, Icons.CONTACTS, () -> {
					if (pick != null && ct.numbers.size() == 1) pick.picked(ct.numbers.get(0)[1], ct.name);
					else host.push(contactScreen(host, ct, pick));
				}).sub(sub).options(() -> host.push(contactScreen(host, ct, null))));
			}
			if (pick == null) {
				out.add(new ListScreen.Item("New contact", Icons.PLUS, () -> Menus.launchAny(host,
						new Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE))));
				out.add(new ListScreen.Item("Open phone's Contacts app", Icons.APPS, () -> Menus.contacts(host)));
			}
			return out;
		}).emptyText("No contacts").t9();
	}

	interface PickNumber { void picked(String number, String name); }

	private static ListScreen contactScreen(final RazrView host, final Contact ct, final PickNumber pick) {
		return new ListScreen(host, ct.name, () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			for (final String[] n : ct.numbers) {
				if (pick != null) {
					out.add(new ListScreen.Item(n[1], Icons.PHONE, () -> {
						host.pop();
						pick.picked(n[1], ct.name);
					}).sub(n[0]));
					continue;
				}
				out.add(new ListScreen.Item("Call " + n[0], Icons.CALLS, () -> call(host, n[1])).sub(n[1]));
				out.add(new ListScreen.Item("Message " + n[0], Icons.MESSAGES, () -> compose(host, n[1], ct.name))
						.sub(n[1]));
			}
			if (pick == null) {
				out.add(new ListScreen.Item("Edit contact", Icons.CONTACTS, () -> Menus.launchAny(host,
						new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, ct.id)))));
			}
			return out;
		});
	}

	// ================================================================== Recent Calls

	public static void openRecentCalls(final RazrView host) {
		host.act.withPermissions(new String[]{Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS},
				() -> host.push(recentCalls(host)));
	}

	private static ListScreen recentCalls(final RazrView host) {
		return new ListScreen(host, "Recent Calls", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			ContentResolver cr = host.act.getContentResolver();
			Map<String, String> names = null;
			try (Cursor cur = cr.query(CallLog.Calls.CONTENT_URI,
					new String[]{CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE},
					null, null, CallLog.Calls.DATE + " DESC")) {
				int n = 0;
				while (cur != null && cur.moveToNext() && n++ < 150) {
					final String number = cur.getString(0);
					String name = cur.getString(1);
					if (name == null || name.isEmpty()) {
						if (names == null) names = nameLookup(host.act, host.act);
						name = nameFor(names, number);
					}
					int type = cur.getInt(2);
					String kind = type == CallLog.Calls.MISSED_TYPE ? "Missed"
							: type == CallLog.Calls.OUTGOING_TYPE ? "Dialed"
							: type == CallLog.Calls.REJECTED_TYPE ? "Declined" : "Received";
					final String who = name;
					out.add(new ListScreen.Item(name, Icons.CALLS, () -> call(host, number))
							.sub(kind + "  ·  " + when(host.act, cur.getLong(3)))
							.options(() -> host.push(callOptions(host, number, who))));
				}
			} catch (Exception ignored) {
			}
			out.add(new ListScreen.Item("Open phone's call log", Icons.APPS, () -> Menus.recentCalls(host)));
			return out;
		}).emptyText("No calls yet");
	}

	private static ListScreen callOptions(final RazrView host, final String number, final String name) {
		return new ListScreen(host, name, () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Call", Icons.CALLS, () -> call(host, number)).sub(number));
			out.add(new ListScreen.Item("Send message", Icons.MESSAGES, () -> compose(host, number, name)));
			out.add(new ListScreen.Item("Save number", Icons.CONTACTS, () -> {
				Intent i = new Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE);
				i.putExtra(ContactsContract.Intents.Insert.PHONE, number);
				Menus.launchAny(host, i);
			}));
			return out;
		});
	}

	// ================================================================== Messages

	public static void openMessages(final RazrView host) {
		host.act.withPermissions(new String[]{Manifest.permission.READ_SMS, Manifest.permission.READ_CONTACTS},
				() -> host.push(messages(host)));
	}

	private static ListScreen messages(final RazrView host) {
		return new ListScreen(host, "Messages", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Create Message", Icons.PLUS, () ->
					host.push(phonebook(host, (num, name) -> compose(host, num, name)))));
			Map<String, String> names = nameLookup(host.act, host.act);
			Map<Long, Boolean> seen = new LinkedHashMap<>();
			try (Cursor cur = host.act.getContentResolver().query(SMS,
					new String[]{"thread_id", "address", "body", "date", "read", "type"}, null, null, "date DESC")) {
				int rows = 0;
				while (cur != null && cur.moveToNext() && rows++ < 3000) {
					final long thread = cur.getLong(0);
					if (seen.containsKey(thread)) continue;
					seen.put(thread, true);
					final String address = cur.getString(1);
					final String who = nameFor(names, address);
					String body = cur.getString(2);
					boolean unread = cur.getInt(4) == 0 && cur.getInt(5) == 1;
					String preview = (body == null ? "" : body.replace('\n', ' '));
					out.add(new ListScreen.Item((unread ? "• " : "") + who, Icons.MESSAGES,
							() -> host.push(new ConversationScreen(host, thread, address, who)))
							.sub(when(host.act, cur.getLong(3)) + "  " + preview));
				}
			} catch (Exception ignored) {
			}
			out.add(new ListScreen.Item("Open phone's Messages app", Icons.APPS, () -> Menus.messages(host)));
			return out;
		});
	}

	/** One message in a conversation. */
	public static final class Msg {
		public final String body;
		public final boolean mine;
		public final long date;

		Msg(String body, boolean mine, long date) {
			this.body = body;
			this.mine = mine;
			this.date = date;
		}
	}

	public static List<Msg> thread(Context c, long threadId) {
		List<Msg> out = new ArrayList<>();
		try (Cursor cur = c.getContentResolver().query(SMS, new String[]{"body", "type", "date"},
				"thread_id=?", new String[]{String.valueOf(threadId)}, "date ASC")) {
			while (cur != null && cur.moveToNext()) {
				int type = cur.getInt(1);
				out.add(new Msg(cur.getString(0) == null ? "" : cur.getString(0), type != 1, cur.getLong(2)));
			}
		} catch (Exception ignored) {
		}
		return out;
	}
}
