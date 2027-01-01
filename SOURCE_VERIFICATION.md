# Meteo.tn source verification notes

Checked public page: https://www.meteo.tn/fr/heures-prieres

The publicly indexed page text confirms these labels and a time after each label:
- AL SOBH
- AL DHOHR
- AL ASR
- AL MAGHREB
- AL ICHA

The site also exposes input/select controls in its indexed page representation. A separate indexed response showed the five prayer entries but did not expose a machine-readable API schema or stable city parameter. The INM catalogue describes prayer times as public data for Tunisia, but does not document this web page's implementation endpoint.

Consequently, the app currently tries to read a city option and form from the HTML response, then parses the explicit visible prayer labels. It does not assume an undocumented API route. Live server-side form submission and JavaScript/AJAX behaviour have not been validated from this environment. A successful five-field parse is required before cache replacement.
