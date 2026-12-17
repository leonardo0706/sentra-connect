# Sentra Connect — Android Auto feasibility

Baseline: V0.3.2. This branch does not yet implement projection.

Official Android Auto categories do not include a general OBD2 dashboard. Do not misclassify the app, spoof installers, or disable security checks. See https://developer.android.com/training/cars and https://developer.android.com/training/cars/parked/auto.

Validation: confirm phone Android Auto version and head-unit compatibility using a parked vehicle; verify ordinary supported apps work. A successful connection does not establish eligibility for Sentra Connect. Desktop Head Unit is the official development test environment, but requires a computer setup. See https://developer.android.com/training/cars/testing/dhu.

Alternative: native Android head unit running the existing APK directly, with Bluetooth Classic SPP support verified before purchase. Keep the phone build and OBD2 validation independent.
