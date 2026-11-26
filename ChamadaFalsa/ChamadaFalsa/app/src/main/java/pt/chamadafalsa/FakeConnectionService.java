package pt.chamadafalsa;

import android.net.Uri;
import android.os.Bundle;
import android.telecom.Connection;
import android.telecom.ConnectionRequest;
import android.telecom.ConnectionService;
import android.telecom.DisconnectCause;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;

/**
 * O Telecom chama este serviço quando pedimos uma chamada recebida.
 * A interface (toque, ecrã de chamada, atender/rejeitar) é toda do marcador do sistema.
 */
public class FakeConnectionService extends ConnectionService {

    @Override
    public Connection onCreateIncomingConnection(PhoneAccountHandle account, ConnectionRequest request) {
        FakeConnection c = new FakeConnection();
        Bundle extras = request.getExtras();
        Uri address = null;
        String name = null;
        if (extras != null) {
            address = extras.getParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS);
            Bundle inner = extras.getBundle(TelecomManager.EXTRA_INCOMING_CALL_EXTRAS);
            name = extras.getString(CallAccount.EXTRA_NAME);
            if (name == null && inner != null) name = inner.getString(CallAccount.EXTRA_NAME);
            if (address == null && inner != null) address = inner.getParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS);
        }
        if (address == null) address = request.getAddress();
        if (address != null) c.setAddress(address, TelecomManager.PRESENTATION_ALLOWED);
        if (name != null) c.setCallerDisplayName(name, TelecomManager.PRESENTATION_ALLOWED);
        c.setRinging();
        return c;
    }

    @Override
    public void onCreateIncomingConnectionFailed(PhoneAccountHandle account, ConnectionRequest request) {
        // O sistema recusou (por ex. já há outra chamada). Nada a fazer.
    }

    static final class FakeConnection extends Connection {
        FakeConnection() {
            setConnectionCapabilities(CAPABILITY_MUTE | CAPABILITY_HOLD | CAPABILITY_SUPPORT_HOLD);
        }

        @Override public void onAnswer() { setActive(); }
        @Override public void onAnswer(int videoState) { setActive(); }
        @Override public void onHold() { setOnHold(); }
        @Override public void onUnhold() { setActive(); }

        @Override public void onReject() { end(DisconnectCause.REJECTED); }
        @Override public void onDisconnect() { end(DisconnectCause.LOCAL); }
        @Override public void onAbort() { end(DisconnectCause.CANCELED); }

        private void end(int cause) {
            setDisconnected(new DisconnectCause(cause));
            destroy();
        }
    }
}
