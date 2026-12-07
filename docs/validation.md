# Validation

The `validate:` root section declares checks on the values of components. They run with the `$validate`
command in an event, or with `result.validate()` in Java.

```yaml
JDialog(name=dialog, title=Product):
    - JButton(name=btnOk, text=OK, onAction=[$validate, save, close])
    - MigLayout: |
        [right]        [grow]
        "Code:"        txtCode
        "Email:"       txtEmail
        "Quantity:"    txtQuantity
        "From:"        txtFrom
        "To:"          txtTo
        >btnOk+*
validate:
    - txtCode.text: {label: Code, mandatory: true, regex: "[A-Z]-[0-9]+", regexMessage: "''{0}'' must be like A-123"}
    - txtEmail.text: {label: Email, email: true}
    - txtQuantity.text: {label: Quantity, type: int, minValue: 1, maxValue: 999}
    - txtFrom.text: {label: From, dateFormat: dd/MM/yyyy}
    - txtTo.text: {label: To, dateFormat: dd/MM/yyyy, greaterOrEqual: txtFrom.text}
```

Each entry is `name.property: {key: value, ...}`, usually the `text` of a field (or `selectedItem`,
`date`, `value`...). The keys:

| Key | Example | Checks |
|---|---|---|
| `label` | `label: Code` | not a check: the field name in the messages (see below). A resource key works. |
| `mandatory` | `mandatory: true` | not empty (spaces only count as empty) |
| `minLength`, `maxLength` | `minLength: 5` | length of the text |
| `type` | `type: int` | a number of that type: `int`, `long`, `short`, `byte`, `double`, `float` |
| `minValue`, `maxValue` | `minValue: 1` | a number not below/above the value |
| `regex` | `regex: "[A-Z]-[0-9]+"` | the whole value matches the regular expression |
| `regexMessage` | `regexMessage: "''{0}'' must be like A-123"` | message for `regex` (`{0}` is the label, `''` is a quote) |
| `dateFormat` | `dateFormat: dd/MM/yyyy` | a valid date in that `SimpleDateFormat` pattern (`MM` is the month, `mm` the minutes) |
| `email` (or `emailAddress`) | `email: true` | an email address |
| `greaterThan`, `greaterOrEqual`, `lessThan`, `lessOrEqual` | `greaterOrEqual: txtFrom.text` | compared with another property (below) |
| `locale` | `locale: it-IT` | locale for `dateFormat` |

An unknown key is an error when building (`Unable to set value on object for key: ...`).

## Rules

- **Empty values are checked only by `mandatory`**: a field without `mandatory` can be left empty even if
  it has `email` or `minLength`.
- If a field is `mandatory` and empty, only the "required" message is shown: its other checks don't run.
- The field name in the messages is, in this order: `label`; the `toolTipText` of the component; the label
  linked to it (a `JLabel` with `labelFor=${name}`, or a string literal at its left in the layout:
  `"Item code:"   txtCode` gives `Item code`). If there is none, the build fails with
  `validate: no field name for [txtCode.text]`.
- A name that is not a component or named object (e.g. misspelled) fails the build with
  `validate: [txtQyt.text] is not the name of a component or named object...`: the validation would never run.
- The messages are listed in the order of the `validate:` section.

## Comparing two fields

`greaterThan`, `greaterOrEqual`, `lessThan` and `lessOrEqual` compare with another property, e.g. a "to"
date that cannot be before the "from" date:

```yaml
validate:
    - dateFrom.date: {label: From}
    - dateTo.date: {label: To, greaterOrEqual: dateFrom.date}
```

- Dates, numbers and strings can be compared. Numeric texts are compared as numbers ("9" < "10"); texts of
  fields with a `dateFormat` are compared as dates.
- Nothing is reported if either value is empty or is not a valid date: `mandatory` and `dateFormat`
  report those.
- The message uses both labels: `"To" cannot be less than "From".` The label of the other field comes from
  its own entry, so give it one (`dateFrom.date: {label: From}`).
- An unknown field or values of types that cannot be compared are a `BuildException`.

## Running the validation

- In an event: `onAction=[$validate, save]`. If there are errors, a dialog lists them, the focus moves to
  the first field in error and the methods after `$validate` are not called.
- In Java: `result.validate()` does the same and returns `true` if there are no errors.
  `result.validate(false)` returns the result without showing anything, and `result.getValidationMessages()`
  returns the messages (`getMessage()`).

## Messages

The default messages are resource keys (`message.error.mandatory`, `message.error.minValue`...), listed in
the [reference](reference.md#built-in-resource-keys), in English, Italian, German and French. Redefine
any of them in a resource bundle of the application to change it:

```properties
message.error.mandatory={0} cannot be empty
```

## Custom validators in Java

For rules that the keys cannot express, add a validator in Java after the build. It runs after the
declared ones. It is an `ICustomValidator`, so a lambda:

```java
result.getValidators().add(list -> {
    if (!password.getText().equals(confirm.getText())) {
        list.add(new ValidationMessage("The two passwords do not match"));
    }
});
```

Use `new ValidationMessage("text")` for the message; the dialog shows it with the others.
