package pt.chamadafalsa;

import android.content.ComponentName;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.telecom.PhoneAccount;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;

/** Regista a "conta de chamadas" da app no Telecom e dispara chamadas recebidas. */
public final class CallAccount {

    public static final String EXTRA_NAME = "pt.chamadafalsa.NAME";
    private static final String ACCOUNT_ID = "chamada_falsa";

    private CallAccount() {}

    public static PhoneAccountHandle handle(Context ctx) {
        return new PhoneAccountHandle(new ComponentName(ctx, FakeConnectionService.class), ACCOUNT_ID);
    }

    public static void register(Context ctx) {
        TelecomManager tm = (TelecomManager) ctx.getSystemService(Context.TELECOM_SERVICE);
        PhoneAccount account = PhoneAccount.builder(handle(ctx), ctx.getString(R.string.account_label))
                .setCapabilities(PhoneAccount.CAPABILITY_CALL_PROVIDER)
                .addSupportedUriScheme(PhoneAccount.SCHEME_TEL)
                .setShortDescription(ctx.getString(R.string.account_label))
                .build();
        tm.registerPhoneAccount(account);
    }

    /** @return true = ativa, false = desativada, null = não foi possível saber. */
    public static Boolean isEnabled(Context ctx) {
        try {
            TelecomManager tm = (TelecomManager) ctx.getSystemService(Context.TELECOM_SERVICE);
            PhoneAccount acc = tm.getPhoneAccount(handle(ctx));
            if (acc == null) return null;
            return acc.isEnabled();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Pede ao sistema para mostrar uma chamada recebida no marcador do telemóvel.
     * Lança SecurityException se a conta de chamadas não estiver ativada.
     */
    public static void ring(Context ctx, String input) {
        register(ctx);
        TelecomManager tm = (TelecomManager) ctx.getSystemService(Context.TELECOM_SERVICE);
        Parsed p = parse(input);
        Bundle extras = new Bundle();
        if (p.number != null) {
            extras.putParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS,
                    Uri.fromParts(PhoneAccount.SCHEME_TEL, p.number, null));
        }
        if (p.name != null) extras.putString(EXTRA_NAME, p.name);
        tm.addNewIncomingCall(handle(ctx), extras);
    }

    /**
     * Interpreta o texto:
     *  "912345678"           -> só número (o marcador mostra o contacto se existir na agenda)
     *  "Mãe"                 -> só nome
     *  "Mãe, 912345678"      -> nome + número
     */
    static Parsed parse(String raw) {
        Parsed p = new Parsed();
        String s = raw == null ? "" : raw.trim();
        String namePart = s, numPart = null;
        int comma = s.lastIndexOf(',');
        if (comma >= 0) {
            namePart = s.substring(0, comma).trim();
            numPart = s.substring(comma + 1).trim();
        } else if (looksLikeNumber(s)) {
            namePart = null;
            numPart = s;
        }
        if (numPart != null && looksLikeNumber(numPart)) p.number = numPart.replaceAll("[\\s\\-()]", "");
        if (namePart != null && !namePart.isEmpty()) p.name = namePart;
        return p;
    }

    private static boolean looksLikeNumber(String s) {
        return s != null && s.matches("\\+?[0-9\\s\\-()]{3,}");
    }

    static final class Parsed {
        String name;
        String number;
    }
}
