package org.apwlabs.krypton.autofill

import android.app.assist.AssistStructure
import android.app.assist.AssistStructure.ViewNode
import android.os.Build
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.O)
object FormReader {
    class Form(
        val usernameId: AutofillId?,
        val passwordId: AutofillId,
        val username: String?,
        val password: String?,
        val webDomain: String?,
        val scheme: String?,
        val packageName: String
    ) {
        val host: String? get() = if (webDomain != null) HostMatch.normalize(webDomain) else "android:$packageName"
        val label: String get() = webDomain ?: packageName
    }

    fun read(structure: AssistStructure): Form? {
        val nodes = ArrayList<ViewNode>()
        var webContent = false
        fun walk(n: ViewNode) {
            if (n.htmlInfo != null) webContent = true
            if (n.autofillId != null && n.visibility == View.VISIBLE && n.autofillType == View.AUTOFILL_TYPE_TEXT) nodes += n
            for (i in 0 until n.childCount) walk(n.getChildAt(i))
        }
        for (i in 0 until structure.windowNodeCount) walk(structure.getWindowNodeAt(i).rootViewNode)

        val infos = nodes.map { n ->
            FieldInfo(
                hints = n.autofillHints?.toList().orEmpty(),
                inputType = n.inputType,
                htmlType = n.htmlInfo?.attributes?.firstOrNull { it.first.equals("type", true) }?.second
            )
        }
        val guess = FormGuess.guess(infos)
        val passwordNode = guess.passwordIndex?.let { nodes[it] } ?: return null
        val usernameNode = guess.usernameIndex?.let { nodes[it] }
        val domain = nodes.firstNotNullOfOrNull { it.webDomain?.takeIf(String::isNotBlank) }
        if (domain == null && webContent) return null
        val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            nodes.firstNotNullOfOrNull { it.webScheme }
        } else {
            null
        }
        fun text(n: ViewNode?) = n?.autofillValue?.takeIf { it.isText }?.textValue?.toString()
        return Form(
            usernameId = usernameNode?.autofillId,
            passwordId = passwordNode.autofillId!!,
            username = text(usernameNode),
            password = text(passwordNode),
            webDomain = domain,
            scheme = scheme,
            packageName = structure.activityComponent.packageName
        )
    }
}