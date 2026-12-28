package org.apwlabs.krypton.autofill

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.*
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import org.apwlabs.krypton.AppSettings
import org.apwlabs.krypton.Pref
import org.apwlabs.krypton.R

/**
 * It never opens the vault. It offers one locked suggestion, and a separate screen unlocks the vault
 * and picks the login. It logs and keeps nothing, except a password you have just submitted and may save.
 */
@RequiresApi(Build.VERSION_CODES.O)
class KryptonAutofillService : AutofillService() {

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onFillRequest(
        request: FillRequest, signal: CancellationSignal, callback: FillCallback
    ) {
        val structure = request.fillContexts.lastOrNull()?.structure
        val form = structure?.let { FormReader.read(it) }
        val host = form?.host
        if (form == null || host == null || form.packageName == packageName || (form.scheme != null && form.scheme != "https")) {
            callback.onSuccess(null); return
        }
        val open = Intent(this, AutofillAuthActivity::class.java).putExtra(
                AutofillAuthActivity.EXTRA_HOST,
                host
            ).putExtra(AutofillAuthActivity.EXTRA_LABEL, form.label)
            .putExtra(AutofillAuthActivity.EXTRA_USERNAME_ID, form.usernameId)
            .putExtra(AutofillAuthActivity.EXTRA_PASSWORD_ID, form.passwordId)
        val flags =
            PendingIntent.FLAG_CANCEL_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val sender = PendingIntent.getActivity(this, host.hashCode(), open, flags).intentSender

        val view = RemoteViews(packageName, R.layout.autofill_item).apply {
            setTextViewText(
                R.id.label, "Krypton · unlock to fill"
            )
        }
        val dataset = Dataset.Builder(view).setAuthentication(sender).apply {
            form.usernameId?.let { setValue(it, null) }
            setValue(form.passwordId, null)
        }.build()

        val response = FillResponse.Builder().addDataset(dataset).apply {
            if (AppSettings(this@KryptonAutofillService).flag(Pref.AutofillSave)) {
                val type =
                    SaveInfo.SAVE_DATA_TYPE_PASSWORD or (if (form.usernameId != null) SaveInfo.SAVE_DATA_TYPE_USERNAME else 0)
                setSaveInfo(
                    SaveInfo.Builder(type, arrayOf(form.passwordId))
                    .apply { form.usernameId?.let { setOptionalIds(arrayOf(it)) } }
                    .setFlags(SaveInfo.FLAG_SAVE_ON_ALL_VIEWS_INVISIBLE).build())
            }
        }.build()
        callback.onSuccess(response)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        val form = request.fillContexts.lastOrNull()?.structure?.let { FormReader.read(it) }
        val host = form?.host
        val password = form?.password
        if (form == null || host == null || password.isNullOrEmpty() || form.packageName == packageName) {
            callback.onSuccess(); return
        }
        val id = PendingSave.write(this, PendingSave.Data(host, form.username.orEmpty(), password))
        val open = Intent(this, AutofillSaveActivity::class.java).putExtra(
            AutofillSaveActivity.EXTRA_ID, id
        )
        val sender = PendingIntent.getActivity(
            this,
            id.hashCode(),
            open,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ).intentSender
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            callback.onSuccess(sender)
        }
    }
}