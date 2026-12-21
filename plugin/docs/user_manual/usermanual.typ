#import "@preview/polylux:0.4.0": *
#import "formatting.typ": *

#show: userguide.with(
   plugin-name: "Transit",
   plugin-version: "0.1.3",
   platform: "ATAK",
   platform-version: "5.8.0",
)


#tak-slide[
  = Overview
#toolbox.side-by-side(columns: (.75fr, 9fr))[
#image("transit_icon.png", width: 70%)
][
Transit draws live public transit vehicles on the ATAK map. It reads
GTFS-Realtime, BusTime and OneBusAway feeds published by transit agencies and
plots each bus, train, tram and ferry where the agency says it is, updating as
the feeds update.

Coverage is 121 agencies across North America and Europe, from the CTA and the
MTA to Transport for London and the Berlin VBB, plus Amtrak nationwide.
]

== What it is for

Transit answers one question: where is the public transit right now. That is
useful for moving a team through a city without a vehicle, for knowing whether
a route is still running, and for putting civilian traffic on the same map as
everything else so nobody has to switch apps to find it.

It is a read-only consumer of public feeds. It does not plan trips, it does not
predict arrivals, and it does not know anything the agency has not published.

== What it never does

Every marker Transit creates is tagged `nevercot`. ATAK will not emit it. No
transit vehicle this plugin draws is ever sent to a TAK server, to a teammate,
or anywhere off the device. This is covered in detail at the end of this manual.
]


#tak-slide[
  = Getting started

#toolbox.side-by-side(columns: (1.5fr, 10fr))[
  #image("transit_icon.png", width: 90%)
][
Transit adds a single item to the ATAK toolbar. Tap it to open the Transit
pane. Tap it again, or close the pane, to put it away.

Closing the pane does not stop the plugin. Agencies you have enabled keep
polling and their vehicles stay on the map. To clear the map, use *All off* in
the pane.
]

== First run

On first open the pane reads the agency registry and shows every agency whose
service area is within 120 km of the current map centre. If the list is empty
you are not near a covered metro:

#align(center)[
  _No transit agencies within 120 km of the map centre._
  _Pan to a covered metro and press Refresh._
]

Pan the map to a city you expect coverage in and press *Refresh*. The list
follows the map, so the agencies you see are always the ones that are relevant
to where you are looking.

== The status line

The cyan line at the top of the pane is the plugin's running commentary: which
agencies are loading, how many vehicles are currently drawn, and any feed that
is failing. If something looks wrong, read that line first. It is usually
already telling you the answer.
]


#tak-slide[
  = The Transit pane

#toolbox.side-by-side(columns: (3fr, 8fr))[
  #image("transit_pane.jpg", width: 62%)
][
Below the status line are four controls:

/ Refresh: Re-read the registry for the current map area and re-poll every
  enabled agency immediately.

/ All off: Disable every agency and remove all transit markers and route lines
  from the map. The fastest way to get a clean map back.

/ Viewport only: When checked, only vehicles inside the current view are drawn.
  Leave it on in a dense metro. Turn it off when you want a whole system at
  once and can afford the markers.

/ Route lines: When checked, Transit draws the shape of each active route
  underneath the vehicles, so a moving marker reads as part of a line rather
  than as a dot in traffic.

Below the controls is the agency list.
]
]


#tak-slide[
  = Agencies

Each row in the list is one agency:

/ Name: Colour-coded. Every agency is assigned its own colour, and that colour
  is used for its vehicles and its route lines on the map. With several
  agencies running at once, colour is how you tell a CTA bus from a Pace bus at
  a glance.

/ Subtitle: The city or metro the agency serves. If a feed uses a protocol the
  plugin does not yet implement, the subtitle says so rather than failing
  silently.

/ Key: Opens the API key dialog. The button reads *Key #sym.checkmark* once a key
  is stored.

/ Checkbox: Enables the agency. Vehicles appear on the next poll.

Enable as many agencies as you like. The practical limit is how many markers
you want on screen, not anything in the plugin.

== API keys

Some agencies require a key before they will serve their feed. Tap *Key*, paste
it in, and the agency starts working.

#align(center)[
  _This feed requires an API key._
  _Keys are stored on this device only._
]

That is exactly what happens. A key you enter is written to this device's ATAK
preferences and used to sign requests to that one agency. It is never sent
anywhere else, never shared with other agencies, and never leaves the device by
any path the plugin controls. Keys are not included in a CoT message, because
the plugin does not send CoT messages at all.
]


#tak-slide[
  = Modes

A multi-modal agency publishes more than one kind of vehicle on a single feed.
Expanding an agency row reveals a row of mode chips:

#align(center)[
  *metro* #h(0.6em) *rail* #h(0.6em) *tram* #h(0.6em) *bus* #h(0.6em)
  *ferry* #h(0.6em) *gondola* #h(0.6em) *funicular*
]

Tap a chip to switch that mode off for that agency. The chips are ordered rail
first and bus fourth on purpose: on a mixed feed the buses are usually the bulk
of the vehicles and the minority modes are the ones you actually went looking
for. Switching off *bus* on a large agency is often the difference between a
readable map and a wall of markers.

Mode settings are per agency and persist across restarts.

== Keeping the map readable

Three controls do most of the work when a city gets busy:

+ *Viewport only* #sym.dash.em draw only what is on screen.
+ Mode chips #sym.dash.em drop the modes you do not care about.
+ The per-agency vehicle cap in settings #sym.dash.em a hard ceiling, 600 by
  default.

Reach for them in that order.
]


#tak-slide[
  = Reading a vehicle

#align(center)[
  #image("transit_map_cta.jpg", width: 74%)

  _CTA vehicles over Chicago, with route lines on._
]
]


#tak-slide[
  = Vehicle detail

Tap any transit marker to open its detail panel. The callsign is built from
what the feed published: the route short name if there is one, otherwise the
raw route id, followed by the vehicle's own destination label, with the
agency's short name in parentheses. A Chicago bus reads something like
*22 Howard (CTA)*.

The remarks field carries the rest:

#toolbox.side-by-side(columns: (1fr, 1fr))[
/ Agency: full agency name
/ Route: short name, with the raw feed id shown in parentheses when the two
  disagree
/ Mode: bus, rail, tram and so on
/ Trip: the feed's trip id
][
/ Vehicle: the agency's own vehicle id
/ Speed: converted to mph, when the feed reports it
/ Occupancy code: the raw GTFS-Realtime occupancy value, when published
/ Feed time: the timestamp the agency attached to the position
]

Where a lookup and the raw feed disagree, Transit shows both. The feed is the
only thing there is to go on when a route table turns out to be wrong, so it
stays visible rather than being quietly corrected.

== Stale vehicles

A vehicle whose last reported position is older than the stale threshold is
removed from the map. The default is 180 seconds. Agencies vary in how
reliably they report, so if vehicles on a particular feed keep vanishing and
reappearing, raise it.
]


#tak-slide[
  = Settings

Transit's settings live in the ATAK settings tree under the plugin's own entry.
Everything there is also reflected in the pane, so the two never disagree.

/ Refresh interval: How often each enabled agency is polled, in seconds.
  Default *30*. Lower means fresher positions and more network traffic. Most
  agencies do not update faster than every 20 to 30 seconds, so going below
  that mostly costs battery.

/ Stale threshold: How old a reported position may be before the vehicle is
  removed, in seconds. Default *180*.

/ Max vehicles per agency: A hard ceiling on markers drawn per agency. Default
  *600*. This is a safety valve for very large feeds, not a tuning knob #sym.dash.em
  if you are hitting it, switch off a mode instead.

/ Registry URL: Where the agency registry is fetched from. Leave it alone
  unless you are running your own registry.

/ Viewport only / Route lines: The same two toggles as the pane.

Enabled agencies, stored API keys and per-agency mode settings all persist
across restarts.
]


#tak-slide[
  = Privacy and network behaviour

#align(center)[
  #image("transit_map_amtrak.jpg", width: 74%)

  _Amtrak, nationwide. Hundreds of vehicles drawn, zero CoT emitted._
]
]


#tak-slide[
  = What leaves the device

Transit talks to two kinds of endpoint and nothing else:

+ The agency registry, to learn which agencies exist and where their feeds are.
+ The feed URLs of the agencies *you have enabled*, to fetch vehicle positions.

An agency you have not enabled is never contacted. The requests carry no
identity, no position, no callsign and no device information. Transit does not
report your location to anybody: it asks a transit agency where its buses are,
which is a question that agency answers identically for everyone who asks.

== No CoT, ever

Every map item Transit creates #sym.dash.em every vehicle marker and every route
line #sym.dash.em is created with the `nevercot` flag set. ATAK will not transmit a
`nevercot` item. A Transit vehicle therefore cannot reach a TAK server, cannot
reach a teammate, and cannot appear on anyone else's map.

This is a deliberate design constraint rather than a default. Transit draws
hundreds of civilian vehicles; pushing those to a server would be noise at
best, and a meaningful waste of bandwidth on a constrained link at worst.

== What is stored

API keys you enter, the list of agencies you have enabled, and your per-agency
mode choices. All of it in this device's ATAK preferences, all of it local.
Transit collects no analytics, keeps no usage history and has no account.

== Permissions

Transit requests no Android permissions of its own. It runs entirely inside
the permissions ATAK already holds.
]


#tak-slide[
  = Troubleshooting

/ The agency list is empty: You are more than 120 km from any covered agency.
  Pan the map to a covered metro and press *Refresh*.

/ An agency is enabled but no vehicles appear: Check the status line first. The
  likely causes are a feed that needs a key, a feed that is temporarily down,
  or every mode switched off for that agency. Late at night, the service may
  simply not be running.

/ Vehicles appear and disappear: The feed is reporting less often than the
  stale threshold allows. Raise the stale threshold.

/ The map is unreadable: Switch on *Viewport only*, then switch off the modes
  you do not need #sym.dash.em usually *bus*.

/ A route id looks wrong: Transit shows the raw feed id alongside the resolved
  short name when they disagree. The raw id is what the agency published.

/ Everything needs to go away now: *All off*.

== Reporting a problem

Transit is open source. Issues and feed corrections are welcome at
`github.com/Chicago-Offline/atak-transit`. When reporting a feed problem,
include the agency name and the text of the status line.
]
