# Feed probe report

Generated 2026-12-03T19:42:44+00:00 by \`tools/probe_feeds.py\`.
This file is **output**, not documentation — do not hand-edit it.

A verdict is an observation at a moment in time from one host on one network.
\`open\` means the feed answered 200 with a body that decoded as GTFS-Realtime and
contained at least one entity. \`dead\` means our URL failed, which is not proof the
agency lacks a feed.

Tally: {"open": 52, "empty": 2, "needs_key": 57, "unreachable": 7, "dead": 1}

## Open — no credential (52)

| City | Agency | Vehicles | First vehicle | Feeds |
|---|---|---|---|---|
| Atlanta | CobbLinc | 41 | 33.94611, -84.5182 | alerts, trip_updates, vehicle_positions |
| Atlanta | Metropolitan Atlanta Rapid Transit Authority (MARTA) | 142 | 33.77507, -84.24715 | trip_updates, vehicle_positions |
| Austin | Capital Metro | 379 | 30.30117, -97.76044 | alerts, trip_updates, vehicle_positions |
| Baltimore | Maryland Transit Administration | 3 | 39.04303, -76.74214 | trip_updates, vehicle_positions |
| Bay Area | Bay Area Rapid Transit (BART) |  | — | alerts, trip_updates |
| Bay Area | Emery Go-Round | 12 | 37.8313, -122.28525 | alerts, trip_updates, vehicle_positions |
| Bay Area | Mountain View Transportation Management Association (MVgo) | 6 | 37.36691, -121.89835 | alerts, trip_updates, vehicle_positions |
| Boston | Massachusetts Bay Transportation Authority (MBTA) | 761 | 42.34996, -71.07792 | alerts, trip_updates, vehicle_positions |
| Cleveland | Greater Cleveland Regional Transit Authority (GCRTA) | 316 | 41.35384, -81.45344 | alerts, trip_updates, vehicle_positions |
| Denver | Regional Transportation District (RTD) | 538 | 40.02717, -105.25828 | alerts, trip_updates, vehicle_positions |
| Denver | Via Mobility | 8 | 40.01736, -105.25877 | alerts, trip_updates, vehicle_positions |
| Edmonton | Edmonton Transit System | 410 | 53.54411, -113.49343 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Beach Cities Transit | 8 | 33.83212, -118.38855 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Big Blue Bus |  | — | alerts, trip_updates, vehicle_positions |
| Los Angeles | Commerce Municipal Bus Lines | 11 | 34.05338, -118.24512 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Montebello Bus Lines | 38 | 34.06318, -118.16895 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Orange County Transportation Authority (OCTA) | 239 | 33.80358, -117.88626 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Pasadena Transit |  | — | alerts, trip_updates |
| Los Angeles | Spirit Bus | 2 | 34.05988, -118.12589 | alerts, trip_updates, vehicle_positions |
| Miami | Broward County Transit | 151 | 26.01097, -80.14191 | alerts, trip_updates, vehicle_positions |
| Miami | South Florida Regional Transportation Authority (Tri-Rail) | 10 | 25.77883, -80.19621 | alerts, trip_updates, vehicle_positions |
| Milwaukee | Milwaukee County Transit System (MCTS) | 188 | 43.06794, -87.92142 | alerts, trip_updates, vehicle_positions |
| Minneapolis | Metro Transit | 761 | 44.98695, -93.25475 | alerts, trip_updates, vehicle_positions |
| Minneapolis | University of Minnesota | 21 | 44.97866, -93.22626 | alerts, trip_updates, vehicle_positions |
| New York | Metropolitan Transit Authority (MTA) | 124 | — | alerts, trip_updates, vehicle_positions |
| New York | NY Waterway | 13 | 40.77137, -74.01259 | alerts, trip_updates, vehicle_positions |
| New York | NYC Ferry |  | — | alerts, trip_updates |
| New York | Nassau Inter-County Express (NICE Bus) |  | — | alerts |
| New York | Staten Island Railway | 10 | — | trip_updates, vehicle_positions |
| Philadelphia | Southeastern Pennsylvania Transportation Authority (SEPTA) | 43 | 40.10163, -75.15459 | alerts, trip_updates, vehicle_positions |
| Phoenix | Valley Metro | 590 | 33.45124, -112.01195 | alerts, trip_updates, vehicle_positions |
| Pittsburgh | Port Authority of Allegheny County | 42 | 40.3396, -80.05859 | alerts, trip_updates, vehicle_positions |
| Portland | Sandy Area Metro | 7 | 45.38344, -122.23215 | alerts, trip_updates, vehicle_positions |
| Portland | South Metro Area Regional Transit (SMART) | 11 | 45.25954, -122.75724 | alerts, trip_updates, vehicle_positions |
| Seattle | Community Transit | 116 | 47.81193, -122.32301 | alerts, trip_updates, vehicle_positions |
| Seattle | Everett Transit | 25 | 47.92147, -122.22291 | alerts, trip_updates, vehicle_positions |
| Seattle | Intercity Transit | 61 | 46.98298, -122.92065 | alerts, trip_updates, vehicle_positions |
| Seattle | King County Metro | 513 | 47.6453, -122.37016 | alerts, trip_updates, vehicle_positions |
| Seattle | Kitsap Transit |  | — | alerts, trip_updates, vehicle_positions |
| Seattle | Puget Sound (OneBusAway) |  | — | api_root |
| South Bend | South Bend Public Transportation Corporation | 23 | 41.68941, -86.18166 | alerts, trip_updates, vehicle_positions |
| St. Louis | Metro St. Louis | 127 | 38.55445, -90.25494 | alerts, trip_updates, vehicle_positions |
| Toronto | Burlington Transit | 49 | 43.30876, -79.85545 | alerts, trip_updates, vehicle_positions |
| Toronto | Durham Region Transit | 120 | 43.84503, -79.00558 | alerts, trip_updates, vehicle_positions |
| Toronto | Hamilton Street Railway | 214 | 43.2244, -79.78565 | alerts, trip_updates, vehicle_positions |
| Toronto | MiWay | 331 | 43.50457, -79.64662 | trip_updates, vehicle_positions |
| Toronto | Toronto Transit Commission (TTC) | 1795 | 43.72851, -79.47588 | vehicle_positions |
| Toronto | York Region Transit | 268 | 43.79707, -79.42496 | trip_updates, vehicle_positions |
| Vancouver | BC Transit (Central Fraser Valley\| Chilliwack\| Agassiz-Harrison \| Hope) | 37 | 49.09022, -122.46348 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Squamish) | 3 | 49.69881, -123.15314 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Sunshine Coast Transit System) | 8 | 49.40659, -123.52887 | alerts, trip_updates, vehicle_positions |
| Washington | Arlington Transit | 49 | 38.87991, -77.10809 | trip_updates, vehicle_positions |

## Credentialed (57)

| City | Agency | Protocol | Auth | Signup |
|---|---|---|---|---|
| Baltimore | Maryland Transit Administration (MTA) Light Rail | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Baltimore | Maryland Transit Administration (MTA) Local Bus | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Baltimore | Maryland Transit Administration (MTA) Metro | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Baltimore | Regional Transportation Agency of Central Maryland (RTA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Bay Area | Alameda-Contra Costa Transit District (AC Transit) | gtfs-rt | query_key | https://api.actransit.org/transit/Account/Register |
| Bay Area | Caltrain | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | San Francisco Bay Ferry | gtfs-rt | header_key | https://goswift.ly/api-key |
| Bay Area | San Francisco Municipal Transportation Agency (SFMTA - Muni) | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | Santa Clara Valley Transportation Authority (VTA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Bay Area | Sonoma-Marin Area Rail Transit (SMART) | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | Tri Delta Transit | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | VINE Transit | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Boston | Merrimack Valley Regional Transit Authority (MVRTA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Chicago | CTA Bus | bustime | query_key | https://www.transitchicago.com/developers/bustracker/ |
| Chicago | CTA Train Tracker | ttpositions | query_key | https://www.transitchicago.com/developers/traintrackerapply/ |
| Chicago | Metra | gtfs-rt | query_key | https://metra.com/developers |
| Detroit | Qline Detroit | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Detroit | Suburban Mobility Authority for Regional Transit (SMART) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Honolulu | TheBus | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Kansas City | Kansas City Area Transportation Authority (KCATA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Las Vegas | Regional Transportation Commission of Southern Nevada (RTC) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Los Angeles | LA Metro | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Los Angeles | MetroLink | gtfs-rt | header_key | https://metrolinktrains.com/about/gtfs/gtfs-rt-access/ |
| Miami | Miami Dade Transit | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Montréal | Exo Chambly-Richelieu-Carignan | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Haut-Saint-Laurent | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo L'Assomption | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo La Presqu'île | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Laurentides | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Le Richelain et Roussillon | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Sorel-Varennes | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Sud-ouest | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Terrebonne-Mascouche | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Vallée du Richelieu | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Ville de Sainte-Julie | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | STM | gtfs-rt | header_key | https://portail.developpeurs.stm.info/apihub/#/ |
| New York | MTA Bus Time (SIRI) | siri | query_key | https://bustime.mta.info/wiki/Developers/Index |
| Pittsburgh | Pittsburgh Regional Transit (TrueTime) | bustime | query_key | https://truetime.portauthority.org/bustime/home.jsp |
| Portland | Sunset Empire Transportation District | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Portland | Tillamook County Transportation District | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Portland | TriMet | gtfs-rt | query_key | https://developer.trimet.org/GTFS.shtml |
| Portland | Washington Park Shuttle | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Sacramento | Nevada County Connects (Gold Country Stage) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Sacramento | San Joaquin Regional Transit District (RTD) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| San Diego | North County Transit District (NCTD) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Seattle | City of Seattle - Streetcar | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Seattle | Pierce Transit | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Seattle | Seattle Children's Hospital Shuttle | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Seattle | Sound Transit | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Seattle | Washington State Ferries | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Vancouver | TransLink Vancouver | gtfs-rt | query_key | https://www.translink.ca/about-us/doing-business-with-translink/app-de |
| Washington | Alexandria Transit Company (DASH) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Washington | DC Streetcar | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Washington | Maryland Transit Administration (MTA) Commuter Bus | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Washington | Virginia Railway Express | gtfs-rt | none |  |
| Washington | Washington Metropolitan Area Transit Authority (WMATA) | gtfs-rt | query_key | https://developer.wmata.com/signup/ |

## Failed or suspect (10)

| City | Agency | Verdict | Detail |
|---|---|---|---|
| Baltimore | Cecil Transit | empty | alerts:empty_feed; trip_updates:empty_feed; vehicle_positions:empty_feed |
| Calgary | Calgary Transit | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| Columbus | Central Ohio Transit Authority | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| Dallas | Denton County Transportation Authority | unreachable | trip_updates:unreachable_from_this_host; vehicle_positions:unreachable_from_this_host |
| Los Angeles | Foothill Transit | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| Los Angeles | Thousand Oaks Transit | empty | alerts:empty_feed |
| Minneapolis | Minnesota Valley Transit Authority | dead | vehicle_positions:http_error |
| Nashville | Nashville MTA WeGo Public Transit | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| Ottawa | Régie intermunicipale de transport des Collines (Transcollines) | unreachable | trip_updates:unreachable_from_this_host; vehicle_positions:unreachable_from_this_host |
| Portland | C-TRAN | unreachable | trip_updates:unreachable_from_this_host; vehicle_positions:unreachable_from_this_host |
