# World Tech Calculator

**World Tech Calculator** is an Android utility app built with Kotlin, Jetpack Compose, and Material Design 3. It combines a basic and scientific calculator, 22 everyday conversion/financial/utility tools, an AI math and reasoning assistant, a multilingual translator, and dual local + cloud persistence across 19 languages.

## Features

- **Calculator**: Basic and scientific modes with DEG/RAD trigonometry, `Ans` memory, live expression preview, adjustable decimal precision, and optional grouped number formatting.
- **22 Specialized Tools**:
  - **Unit Converters (13)**: Length, Area, Volume, Mass, Time, Data (SI & IEC), Temperature, Currency (manual exchange rate), Speed, Pressure, Energy, Power, and Fuel Consumption.
  - **Finance (4)**: Loan amortization calculator, Tax (add/extract), Tip & bill splitter, and Discount calculator.
  - **Utilities (5)**: Percentage calculator, Date difference & offset calculator, Number base converter (BIN/OCT/DEC/HEX), BMI calculator, and Offline Math & Science Formulas.
- **AI Assistant**: Multi-conversation chat with reasoning modes (Auto, Quick Answer, Deep Thinking, Deep Research, Expert), camera/image/PDF attachment analysis, voice input, text-to-speech, personalization preferences & memory notes, and an offline math solver fallback.
- 
- **History & Export**: Searchable/filterable calculation history synced to Cloud Firestore when signed in or stored locally with Room when offline, plus CSV export via `FileProvider`.
- **Guest/Offline Mode & Google Sign-In**: Works offline with Room storage and an optional 24-hour offline AI trial, or sign in with Google via Android Credential Manager for cloud sync across devices.
- **Notifications & Legal**: Optional daily reminder notifications, in-app feedback dialog, Privacy Policy, Data & Permissions summary, and Copyright & Terms.
