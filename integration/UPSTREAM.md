# AutoLink Mirror integration

AutoLink's new launcher UI overlays Fermata v2.0.3, upstream commit e7e95d178dbf74995e215e01cb607668a9a0ca0f:
https://github.com/AndreyPavlenko/Fermata/tree/e7e95d178dbf74995e215e01cb607668a9a0ca0f

Original software copyright its contributors; GPL-3.0. Full GPL text in LICENSE.
The workflow retrieves that exact corresponding source, and integration/apply_autolink.py plus
integration/LauncherActivity.java reproduce the local changes. Source and modifications are
public under GPL-3.0; the AutoLink launcher UI is distinct and is supplied without warranty.

The normal upstream projection/mirroring engine, capture-consent flow, and accessibility-based
touch dispatcher are reused. No rooting, installer impersonation, security modification,
or bypass of vehicle-motion restrictions is implemented by the AutoLink overlay.
The optional navigation-template fullscreen service is not registered by this overlay.
A working standalone APK still depends on whether Android Auto 18.2 accepts the projection app.
Use only while parked. The physical S20 FE + USB head unit must be tested independently.
