# Background tasks

A method annotated with `@DoInBackground` runs on a background thread (a `SwingWorker`) when an event calls
it, so the GUI stays responsive. By default a modal dialog shows the progress. The dialog belongs to the window
of the component that started the task (also through a menu): it stays above that window, and a tiling window
manager such as i3 shows it floating.

```yaml
- JButton(name=btnRefresh, text=Refresh, onAction=[load, showOrders])
```

```java
@DoInBackground(progressMessage = "Loading orders...")
private void load(BackgroundEvent event) {
    loaded = service.findAll();           // background thread: no Swing calls here
}

private void showOrders() {               // event dispatch thread, after load() has finished
    ordersModel.setOrders(loaded);
}
```

## Rules

- The method must have exactly one parameter, a `BackgroundEvent` (also when it does not use it).
- **Do not touch Swing components in the background method.** Keep the result in a field and use it in
  the next method of the list, which runs on the event dispatch thread after the background one has
  finished.
- The component that started the task (e.g. the button) is disabled until the task ends: no double
  clicks.
- If the task is cancelled, the methods after it are not called.
- An exception in the background method is rethrown on the event dispatch thread and the methods after
  it are not called. To show it to the user, add [onException](events.md#exceptions-onexception) to the
  component: it is called on the event dispatch thread, then `backgroundTaskEnded`.

## @DoInBackground attributes

| Attribute | Default | Meaning |
|---|---|---|
| `progressMessage` | `label.processing` ("Processing...") | message in the dialog; a resource key or a text |
| `blocking` | `true` | show a modal progress dialog while the task runs |
| `cancelable` | `false` | the dialog has a Cancel button |
| `indeterminateProgress` | `true` | progress bar without values; set `false` to use the values below |
| `progressStart`, `progressEnd`, `progressValue` | `1`, `100`, `1` | progress bar range and initial value |

## Progress and cancel

```java
@DoInBackground(cancelable = true, indeterminateProgress = false, progressEnd = 100)
private void importFile(BackgroundEvent event) {
    for (int i = 0; i < rows.size(); i++) {
        if (event.getCancelStatus() == CancelStatus.REQUESTED) {   // the user pressed Cancel
            event.setCancelStatus(CancelStatus.COMPLETED);         // confirm: the task stops here
            return;
        }
        importRow(rows.get(i));
        event.setProgressValue(i * 100 / rows.size());
        event.setProgressMessage("Row " + (i + 1) + " of " + rows.size());
    }
}
```

Setting the cancel status to `COMPLETED` from the method also stops the list (the following methods are
not called), e.g. when there is nothing to do.

## Without a dialog

`@DoInBackground(blocking = false)` runs the task without any dialog. To show the progress somewhere else
(a status bar), add a listener:

```java
result.addBackgroundEventListener(new BackgroundEventListener() {          // this window only
    public void backgroundTaskStarted(BuildResult r, BackgroundEvent event) { statusBar.setBusy(true); }
    public void backgroundTaskEnded(BuildResult r, BackgroundEvent event) { statusBar.setBusy(false); }
});
SwingJavaBuilder.getConfig().addBackgroundEventListener(listener);          // every window
```

`backgroundTaskEnded` is called once, when the task has finished: after the methods that follow it in the
list, or when it fails. `BackgroundEvent` fires property change events for its progress and message.

A custom `IBackgroundProcessingHandler` must call `done(...)` on the callback it receives when the task has
finished (or `failed(error)`), otherwise the following methods and `backgroundTaskEnded` are not called.
