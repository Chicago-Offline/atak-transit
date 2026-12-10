# Feed probe report

Generated 2026-12-09T23:46:40+00:00 by \`tools/probe_feeds.py\`.
This file is **output**, not documentation — do not hand-edit it.

A verdict is an observation at a moment in time from one host on one network.
The international additions were checked on 2026-12-09; older rows retain their
previous observations. See each agency's `probe.checked_at` in the registry.
\`open\` means the feed answered 200 with a body that decoded as GTFS-Realtime and
contained at least one entity. \`dead\` means our URL failed, which is not proof the
agency lacks a feed.

Tally: {"open": 62, "unreachable": 8, "empty": 2, "needs_key": 56, "dead": 1}

## Open — no credential (62)

| City | Agency | Vehicles | First vehicle | Feeds |
|---|---|---|---|---|
| Adelaide | Adelaide Metro | 450 | -34.96623, 138.59956 | vehicle_positions |
| Atlanta | CobbLinc | 42 | 33.91095, -84.4653 | alerts, trip_updates, vehicle_positions |
| Atlanta | Metropolitan Atlanta Rapid Transit Authority (MARTA) | 147 | 33.77229, -84.25163 | trip_updates, vehicle_positions |
| Baltimore | Maryland Transit Administration | 4 | 39.26681, -76.68267 | trip_updates, vehicle_positions |
| Bay Area | Bay Area Rapid Transit (BART) |  | — | alerts, trip_updates |
| Bay Area | Emery Go-Round | 12 | 37.82719, -122.26881 | alerts, trip_updates, vehicle_positions |
| Bay Area | Mountain View Transportation Management Association (MVgo) | 6 | 37.36707, -121.89839 | alerts, trip_updates, vehicle_positions |
| Bordeaux | Transports Bordeaux Metropole (TBM) | 47 | 44.90262, -0.70027 | vehicle_positions |
| Boston | Massachusetts Bay Transportation Authority (MBTA) | 776 | 42.36602, -71.09278 | alerts, trip_updates, vehicle_positions |
| Brisbane | Translink South East Queensland | 1234 | -27.23786, 153.01723 | vehicle_positions |
| Canada | Via Rail Canada | 50 | — | vehicle_positions |
| Chicago | CTA Train Tracker | 78 | 41.97798, -87.65867 | vehicle_positions |
| Cleveland | Greater Cleveland Regional Transit Authority (GCRTA) | 318 | 41.35384, -81.45344 | alerts, trip_updates, vehicle_positions |
| Denver | Regional Transportation District (RTD) | 536 | 40.15228, -105.11588 | alerts, trip_updates, vehicle_positions |
| Denver | Via Mobility | 10 | 40.02917, -105.23781 | alerts, trip_updates, vehicle_positions |
| Edmonton | Edmonton Transit System | 420 | 53.55113, -113.57721 | alerts, trip_updates, vehicle_positions |
| Helsinki | Helsinki Region Transport (HSL) | 110 | 60.17267, 24.72594 | vehicle_positions |
| Lisbon | Carris Metropolitana | 228 | 38.68774, -9.35116 | vehicle_positions |
| Los Angeles | Beach Cities Transit | 8 | 33.83859, -118.38796 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Big Blue Bus |  | — | alerts, trip_updates, vehicle_positions |
| Los Angeles | Commerce Municipal Bus Lines | 11 | 34.02325, -118.20084 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Montebello Bus Lines | 37 | 34.03355, -118.15266 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Orange County Transportation Authority (OCTA) | 247 | 33.75704, -117.86769 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Pasadena Transit |  | — | alerts, trip_updates |
| Los Angeles | Spirit Bus | 2 | 34.05892, -118.11246 | alerts, trip_updates, vehicle_positions |
| Miami | Broward County Transit | 153 | 25.96876, -80.14451 | alerts, trip_updates, vehicle_positions |
| Miami | South Florida Regional Transportation Authority (Tri-Rail) | 10 | 25.77883, -80.19621 | alerts, trip_updates, vehicle_positions |
| Miami-Orlando | Brightline | 10 | — | vehicle_positions |
| Milwaukee | Milwaukee County Transit System (MCTS) | 187 | 42.98253, -87.91139 | alerts, trip_updates, vehicle_positions |
| Minneapolis | Metro Transit | 788 | 45.06474, -93.25272 | alerts, trip_updates, vehicle_positions |
| Minneapolis | University of Minnesota | 21 | 44.9778, -93.18872 | alerts, trip_updates, vehicle_positions |
| Nationwide | Amtrak | 177 | 30.11303, -93.74441 | vehicle_positions |
| New York | Metropolitan Transit Authority (MTA) | 129 | — | alerts, trip_updates, vehicle_positions |
| New York | NY Waterway | 14 | 40.77137, -74.01258 | alerts, trip_updates, vehicle_positions |
| New York | NYC Ferry |  | — | alerts, trip_updates |
| New York | Nassau Inter-County Express (NICE Bus) |  | — | alerts |
| New York | Staten Island Railway | 10 | — | trip_updates, vehicle_positions |
| Philadelphia | Southeastern Pennsylvania Transportation Authority (SEPTA) | 44 | 40.18876, -75.09534 | alerts, trip_updates, vehicle_positions |
| Phoenix | Valley Metro | 593 | 33.45333, -111.94807 | alerts, trip_updates, vehicle_positions |
| Pittsburgh | Port Authority of Allegheny County | 43 | 40.3396, -80.05859 | alerts, trip_updates, vehicle_positions |
| Portland | Sandy Area Metro | 7 | 45.39582, -122.25427 | alerts, trip_updates, vehicle_positions |
| Portland | South Metro Area Regional Transit (SMART) | 11 | 45.26182, -122.69824 | alerts, trip_updates, vehicle_positions |
| Rome | Roma Servizi per la Mobilita | 229 | 41.87994, 12.57323 | vehicle_positions |
| Seattle | Community Transit | 121 | 47.8797, -122.23838 | alerts, trip_updates, vehicle_positions |
| Seattle | Everett Transit | 24 | 47.92987, -122.26083 | alerts, trip_updates, vehicle_positions |
| Seattle | Intercity Transit | 62 | 47.04149, -122.90112 | alerts, trip_updates, vehicle_positions |
| Seattle | King County Metro | 530 | 47.62673, -122.36272 | alerts, trip_updates, vehicle_positions |
| Seattle | Kitsap Transit |  | — | alerts, trip_updates, vehicle_positions |
| Seattle | Puget Sound (OneBusAway) |  | — | api_root |
| South Bend | South Bend Public Transportation Corporation | 23 | 41.71942, -86.18775 | alerts, trip_updates, vehicle_positions |
| St. Louis | Metro St. Louis | 132 | 38.59995, -90.21217 | alerts, trip_updates, vehicle_positions |
| Toronto | Burlington Transit | 49 | 43.31315, -79.85634 | alerts, trip_updates, vehicle_positions |
| Toronto | Durham Region Transit | 121 | 43.88745, -79.03712 | alerts, trip_updates, vehicle_positions |
| Toronto | Hamilton Street Railway | 226 | 43.2143, -79.7853 | alerts, trip_updates, vehicle_positions |
| Toronto | MiWay | 348 | 43.57468, -79.76041 | trip_updates, vehicle_positions |
| Toronto | Toronto Transit Commission (TTC) | 1846 | 43.74038, -79.41891 | vehicle_positions |
| Toronto | York Region Transit | 291 | 43.8103, -79.45327 | trip_updates, vehicle_positions |
| Vancouver | BC Transit (Central Fraser Valley\| Chilliwack\| Agassiz-Harrison \| Hope) | 36 | 49.19572, -122.7902 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Squamish) | 3 | 49.70438, -123.14608 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Sunshine Coast Transit System) | 9 | 49.42036, -123.64415 | alerts, trip_updates, vehicle_positions |
| Venice | ACTV Navigazione | 31 | 45.42472, 12.36265 | vehicle_positions |
| Washington | Arlington Transit | 52 | 38.89465, -77.06993 | trip_updates, vehicle_positions |

## Credentialed (56)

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
| Chicago | Metra | gtfs-rt | bearer | https://metra.com/developers |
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

## Failed or suspect (11)

| City | Agency | Verdict | Detail |
|---|---|---|---|
| Austin | Capital Metro | unreachable | alerts:unreachable_from_this_host; trip_updates:http_error; vehicle_positions:http_error |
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
