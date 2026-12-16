package io.github.woxakv.koreaderlauncher.domain.receive

/** What the web page another device sends a book from says. The UI layer supplies it in the App language. */
interface ReceivePageWords {
    fun formTitle(): String
    fun formExplanation(): String
    fun send(): String
    fun sendMore(): String
    fun notFound(): Pair<String, String>
    fun notAllowed(): Pair<String, String>
    fun tooLarge(): Pair<String, String>
    fun couldNotSendTitle(): String
    fun notUnderstood(): String
    fun noFileChosen(): String
    fun sentTitle(): String
    fun notSavedTitle(): String

    /** What happened to the file [offered]. */
    fun outcome(offered: String, result: ReceiveResult): String

    object English : ReceivePageWords {
        override fun formTitle() = "Send a book"
        override fun formExplanation() = "Choose one or more book files to send to the launcher's Books folder."
        override fun send() = "Send"
        override fun sendMore() = "Send more books"
        override fun notFound() = "Not found" to "This address is not the one shown on the device."
        override fun notAllowed() = "Not allowed" to "Use the page to pick a file."
        override fun tooLarge() = "Too large" to "That file is too large."
        override fun couldNotSendTitle() = "Could not send"
        override fun notUnderstood() = "The upload was not understood."
        override fun noFileChosen() = "No file was chosen."
        override fun sentTitle() = "Sent"
        override fun notSavedTitle() = "Not saved"
        override fun outcome(offered: String, result: ReceiveResult) = when (result) {
            is ReceiveResult.Saved -> "Saved as ${result.name}."
            ReceiveResult.NotABook -> "$offered: not a book format the Library can show (EPUB, PDF, CBZ and so on)."
            ReceiveResult.NoBooksFolder, ReceiveResult.NeedsWriteAccess ->
                "$offered: the launcher has no Books folder it can write to. Choose one in Settings > Reading Sources."
            ReceiveResult.Failed -> "$offered: could not be saved."
        }
    }
}
