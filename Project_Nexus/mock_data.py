"""Synthetic knowledge base for a fictional creative-media agency.

The data is intentionally structured so that the *answers* to the three
benchmark scenarios in compare.py live across MULTIPLE entities and only fully
resolve when relationships are followed. This is what lets GraphRAG out-perform
flat vector retrieval on multi-hop questions.

The set is deliberately larger than the three benchmark scenarios require: the
extra people, campaigns, skills, tools, decisions, and documents act as
realistic *distractors* (other approvers, other copywriters, overlapping
skills, unrelated prose) so retrieval quality is tested under noise.

Every list below uses an "id" field whose value doubles as the node identifier
inside the NetworkX graph built in app.py. RELATIONSHIPS reference those ids.
"""

# ---------------------------------------------------------------------------
# 1. PEOPLE
# ---------------------------------------------------------------------------
CREATIVE_TALENT = [
    {
        "id": "Sarah Jenkins",
        "role": "Executive Creative Director",
        "department": "Leadership",
        "bio": "Holds final sign-off authority on flagship campaigns and "
               "high-budget production decisions.",
    },
    {
        "id": "Marcus Vance",
        "role": "Creative Director",
        "department": "Brand",
        "bio": "Owns brand identity work and gives final approval on "
               "rebranding direction.",
    },
    {
        "id": "Elena Rostova",
        "role": "AR Experience Designer",
        "department": "Immersive",
        "bio": "Specializes in augmented-reality filters and interactive "
               "social experiences.",
    },
    {
        "id": "Kai Tanaka",
        "role": "Senior Copywriter",
        "department": "Editorial",
        "bio": "Crafts brand voice and proposes bold conceptual directions.",
    },
    {
        "id": "Diego Marquez",
        "role": "Virtual Production Supervisor",
        "department": "Immersive",
        "bio": "Runs LED-volume shoots and real-time rendering pipelines.",
    },
    {
        "id": "Priya Nair",
        "role": "Art Director",
        "department": "Design",
        "bio": "Leads visual systems and color-palette development.",
    },
    {
        "id": "Liam O'Brien",
        "role": "Motion Designer",
        "department": "Design",
        "bio": "Designs title sequences and broadcast motion graphics.",
    },
    {
        "id": "Aisha Bello",
        "role": "Sound Designer",
        "department": "Audio",
        "bio": "Composes scores and designs sound for film and trailers.",
    },
    {
        "id": "Carlos Mendez",
        "role": "3D Environment Artist",
        "department": "Immersive",
        "bio": "Builds photoreal 3D environments for virtual production and "
               "trailers.",
    },
    {
        "id": "Hannah Schmidt",
        "role": "UX Designer",
        "department": "Digital",
        "bio": "Designs and prototypes digital product and onboarding "
               "experiences.",
    },
    {
        "id": "Raj Patel",
        "role": "Analytics Strategist",
        "department": "Strategy",
        "bio": "Turns campaign data into narrative dashboards and insights.",
    },
    {
        "id": "Nina Volkova",
        "role": "Account Director",
        "department": "Client Services",
        "bio": "Owns client relationships and leads cross-functional account "
               "teams.",
    },
    {
        "id": "Tom Becker",
        "role": "Director of Photography",
        "department": "Production",
        "bio": "Lights and shoots live-action film, from spots to launch "
               "films.",
    },
    {
        "id": "Mei Lin",
        "role": "Junior Copywriter",
        "department": "Editorial",
        "bio": "Writes campaign copy and supports brand-voice development.",
    },
]

# ---------------------------------------------------------------------------
# 2. CAMPAIGNS / PROJECTS
# ---------------------------------------------------------------------------
CAMPAIGNS = [
    {
        "id": "Lumina Electric SUV Global Launch",
        "client": "Lumina Motors",
        "year": 2025,
        "summary": "Worldwide launch campaign for Lumina's flagship electric "
                   "SUV, built around photoreal virtual environments.",
    },
    {
        "id": "Neon Pulse Music Festival Promo",
        "client": "Neon Pulse",
        "year": 2024,
        "summary": "Social-first promotional campaign for a music festival "
                   "featuring interactive augmented-reality filters.",
    },
    {
        "id": "Apex Wearables Rebranding",
        "client": "Apex Wearables",
        "year": 2025,
        "summary": "Full visual rebrand of a wearables-tech company moving "
                   "toward a futuristic holographic identity.",
    },
    {
        "id": "Verdant Skincare Sustainability Series",
        "client": "Verdant Naturals",
        "year": 2024,
        "summary": "A documentary-style series for a skincare brand "
                   "spotlighting sustainable sourcing and packaging.",
    },
    {
        "id": "Pulse Athletics Super Bowl Spot",
        "client": "Pulse Athletics",
        "year": 2025,
        "summary": "A high-energy live-action Super Bowl commercial for an "
                   "athletic-wear brand.",
    },
    {
        "id": "Aurora Bank Trust Rebuild",
        "client": "Aurora Bank",
        "year": 2024,
        "summary": "A reputation campaign repositioning a retail bank around "
                   "human, trustworthy messaging.",
    },
    {
        "id": "Cosmo Streaming Launch Trailer",
        "client": "Cosmo Media",
        "year": 2025,
        "summary": "A cinematic launch trailer for a new streaming platform.",
    },
]

# ---------------------------------------------------------------------------
# 3. SKILLS
# ---------------------------------------------------------------------------
SKILLS = [
    {
        "id": "Spark AR Filter Design",
        "category": "Immersive",
        "description": "Building augmented-reality face and world filters for "
                       "social platforms.",
    },
    {
        "id": "Virtual Production",
        "category": "Production",
        "description": "Real-time in-camera VFX using LED volumes and game "
                       "engines.",
    },
    {
        "id": "Copywriting",
        "category": "Editorial",
        "description": "Concept-driven brand and campaign copy.",
    },
    {
        "id": "Color Theory",
        "category": "Design",
        "description": "Palette systems and visual-identity color work.",
    },
    {
        "id": "Motion Graphics",
        "category": "Design",
        "description": "Animated typography, title sequences, and broadcast "
                       "graphics.",
    },
    {
        "id": "Sound Design",
        "category": "Audio",
        "description": "Scoring, foley, and audio post for film and trailers.",
    },
    {
        "id": "3D Environment Art",
        "category": "Immersive",
        "description": "Modeling and texturing photoreal 3D worlds.",
    },
    {
        "id": "UX Prototyping",
        "category": "Digital",
        "description": "Interactive product and onboarding-flow prototypes.",
    },
    {
        "id": "Data Storytelling",
        "category": "Strategy",
        "description": "Turning analytics into narrative-driven dashboards.",
    },
    {
        "id": "Cinematography",
        "category": "Production",
        "description": "Lighting and camera work for live-action film.",
    },
]

# ---------------------------------------------------------------------------
# 4. TOOLS
# ---------------------------------------------------------------------------
CREATIVE_TOOLS = [
    {
        "id": "Unreal Engine 5",
        "vendor": "Epic Games",
        "use_case": "Real-time virtual production and photoreal environment "
                    "rendering.",
    },
    {
        "id": "Spark AR Studio",
        "vendor": "Meta",
        "use_case": "Authoring augmented-reality filters for social platforms.",
    },
    {
        "id": "Adobe After Effects",
        "vendor": "Adobe",
        "use_case": "Motion graphics and compositing.",
    },
    {
        "id": "Cinema 4D",
        "vendor": "Maxon",
        "use_case": "3D motion graphics and animation.",
    },
    {
        "id": "Pro Tools",
        "vendor": "Avid",
        "use_case": "Audio recording, scoring, and post-production.",
    },
    {
        "id": "Figma",
        "vendor": "Figma",
        "use_case": "Collaborative interface design and prototyping.",
    },
    {
        "id": "DaVinci Resolve",
        "vendor": "Blackmagic Design",
        "use_case": "Editing, color grading, and finishing.",
    },
    {
        "id": "Blender",
        "vendor": "Blender Foundation",
        "use_case": "Open-source 3D modeling and rendering.",
    },
]

# ---------------------------------------------------------------------------
# 5. DECISIONS (the "memory" of why things happened)
# ---------------------------------------------------------------------------
CREATIVE_DECISIONS = [
    {
        "id": "Utilize Virtual Production Stages over Location Scouting",
        "rationale": "Switching to virtual sets cut location costs and gave the "
                     "team photoreal control of lighting for the SUV reveal.",
        "status": "Approved",
    },
    {
        "id": "Approve Radical Palette Shift from Tech Black to Holographic "
              "Gradients",
        "rationale": "A bold move away from the legacy 'tech black' look toward "
                     "iridescent holographic gradients to signal innovation.",
        "status": "Approved",
    },
    {
        "id": "Adopt Recyclable Set Materials for the Verdant Series",
        "rationale": "Replacing single-use sets with recyclable, reusable "
                     "materials to align production with the brand's "
                     "sustainability promise.",
        "status": "Approved",
    },
    {
        "id": "Use Practical Pyrotechnics over CGI for the Pulse Athletics Spot",
        "rationale": "Choosing real, on-set pyrotechnics over CGI for visceral "
                     "authenticity in the hero shots.",
        "status": "Approved",
    },
    {
        "id": "Reposition Aurora Bank Voice from Corporate to Human",
        "rationale": "Shifting the bank's tone from formal corporate-speak to "
                     "plain, empathetic, human language.",
        "status": "Approved",
    },
    {
        "id": "Score the Cosmo Trailer with an Original Orchestral Theme",
        "rationale": "Commissioning a bespoke orchestral score instead of "
                     "licensed library music to give the platform a signature "
                     "sound.",
        "status": "Approved",
    },
]

# ---------------------------------------------------------------------------
# 6. DOCUMENTS (free-text prose; chunked for the vector baseline AND attached
#    to graph nodes for GraphRAG supporting detail)
#
#    Note: documents linked via DOCUMENTED_IN are reachable during graph
#    traversal. The final two (skills matrix, resourcing plan) are intentionally
#    NOT graph-linked -- they exist only in the vector corpus as distractors.
# ---------------------------------------------------------------------------
CREATIVE_DOCUMENTS = [
    {
        "id": "Lumina Production Memo",
        "content": (
            "Production memo for the Lumina Electric SUV Global Launch. After "
            "extensive review the team chose to utilize virtual production "
            "stages over location scouting. Executive Creative Director Sarah "
            "Jenkins gave the final approval. Virtual Production Supervisor "
            "Diego Marquez ran the Unreal Engine 5 LED-volume shoot that "
            "rendered the photoreal desert and city environments in-camera, "
            "removing the need for international location travel."
        ),
    },
    {
        "id": "Neon Pulse Retrospective",
        "content": (
            "Retrospective on the Neon Pulse Music Festival Promo. Elena "
            "Rostova led the interactive component, designing a suite of "
            "augmented-reality filters in Spark AR Studio that fans used to "
            "share festival moments. Her Spark AR Filter Design work drove a "
            "large lift in social engagement and became the template for "
            "future social-first activations."
        ),
    },
    {
        "id": "Apex Rebrand Brief",
        "content": (
            "Creative brief for the Apex Wearables Rebranding. Senior "
            "copywriter Kai Tanaka proposed a radical visual palette shift "
            "from the legacy tech black to holographic gradients. Creative "
            "Director Marcus Vance gave the final approval after a brand "
            "review with Art Director Priya Nair, who built the new gradient "
            "color system."
        ),
    },
    {
        "id": "Immersive Team Charter",
        "content": (
            "The Immersive department covers both augmented reality and "
            "virtual production. It pairs AR experience designers with virtual "
            "production supervisors and 3D environment artists to deliver "
            "social filters and in-camera VFX for major product launches."
        ),
    },
    {
        "id": "Verdant Sustainability Report",
        "content": (
            "Sustainability report for the Verdant Skincare Sustainability "
            "Series. Art Director Priya Nair proposed adopting recyclable set "
            "materials, and Executive Creative Director Sarah Jenkins approved "
            "the switch. Director of Photography Tom Becker shot the series "
            "using natural light to reinforce the eco message."
        ),
    },
    {
        "id": "Pulse Athletics Shoot Plan",
        "content": (
            "Shoot plan for the Pulse Athletics Super Bowl Spot. Director of "
            "Photography Tom Becker proposed using practical pyrotechnics over "
            "CGI for authenticity, a call approved by Executive Creative "
            "Director Sarah Jenkins. Final color was graded in DaVinci "
            "Resolve, and motion designer Liam O'Brien handled the title "
            "sequence."
        ),
    },
    {
        "id": "Aurora Bank Brand Audit",
        "content": (
            "Brand audit for the Aurora Bank Trust Rebuild. Junior copywriter "
            "Mei Lin proposed repositioning the bank's voice from corporate to "
            "human, approved by Creative Director Marcus Vance. UX designer "
            "Hannah Schmidt prototyped the new onboarding flow in Figma, and "
            "analytics strategist Raj Patel built the trust-metrics dashboard."
        ),
    },
    {
        "id": "Cosmo Trailer Sound Brief",
        "content": (
            "Sound brief for the Cosmo Streaming Launch Trailer. Sound "
            "designer Aisha Bello proposed scoring the trailer with an "
            "original orchestral theme, approved by Creative Director Marcus "
            "Vance and produced in Pro Tools. 3D environment artist Carlos "
            "Mendez built the title-world environments in Blender and Unreal "
            "Engine 5."
        ),
    },
    {
        "id": "Agency Skills Matrix",
        "content": (
            "Agency-wide skills matrix. Tracks coverage across virtual "
            "production, Spark AR filter design, motion graphics, sound "
            "design, 3D environment art, UX prototyping, cinematography, "
            "copywriting, color theory, and data storytelling, mapping each "
            "discipline to the talent qualified in it."
        ),
    },
    {
        "id": "Q4 2025 Resourcing Plan",
        "content": (
            "Q4 2025 resourcing plan. Forecasts utilization across the "
            "immersive, design, editorial, audio, and production teams, flags "
            "Spark AR and virtual production as the most over-subscribed "
            "skills, and proposes cross-training junior staff to relieve "
            "bottlenecks."
        ),
    },
]

# ---------------------------------------------------------------------------
# 7. RELATIONSHIPS  ->  (source_id, RELATION_TYPE, target_id)
#    These directed edges are the structural backbone GraphRAG traverses.
# ---------------------------------------------------------------------------
RELATIONSHIPS = [
    # --- Lumina: virtual production decision -------------------------------
    ("Lumina Electric SUV Global Launch", "HAS_DECISION",
     "Utilize Virtual Production Stages over Location Scouting"),
    ("Utilize Virtual Production Stages over Location Scouting", "APPROVED_BY",
     "Sarah Jenkins"),
    ("Utilize Virtual Production Stages over Location Scouting", "INVOLVES_TOOL",
     "Unreal Engine 5"),
    ("Utilize Virtual Production Stages over Location Scouting", "APPLIES_SKILL",
     "Virtual Production"),
    ("Lumina Electric SUV Global Launch", "DOCUMENTED_IN",
     "Lumina Production Memo"),
    ("Sarah Jenkins", "LEADS", "Lumina Electric SUV Global Launch"),
    ("Diego Marquez", "WORKED_ON", "Lumina Electric SUV Global Launch"),
    ("Diego Marquez", "HAS_SKILL", "Virtual Production"),
    ("Diego Marquez", "USES_TOOL", "Unreal Engine 5"),

    # --- Neon Pulse: Spark AR filter work ----------------------------------
    ("Elena Rostova", "HAS_SKILL", "Spark AR Filter Design"),
    ("Elena Rostova", "WORKED_ON", "Neon Pulse Music Festival Promo"),
    ("Elena Rostova", "USES_TOOL", "Spark AR Studio"),
    ("Neon Pulse Music Festival Promo", "USED_SKILL", "Spark AR Filter Design"),
    ("Neon Pulse Music Festival Promo", "DOCUMENTED_IN",
     "Neon Pulse Retrospective"),
    ("Spark AR Filter Design", "AUTHORED_WITH", "Spark AR Studio"),

    # --- Apex: radical palette shift ---------------------------------------
    ("Apex Wearables Rebranding", "HAS_DECISION",
     "Approve Radical Palette Shift from Tech Black to Holographic Gradients"),
    ("Approve Radical Palette Shift from Tech Black to Holographic Gradients",
     "PROPOSED_BY", "Kai Tanaka"),
    ("Approve Radical Palette Shift from Tech Black to Holographic Gradients",
     "APPROVED_BY", "Marcus Vance"),
    ("Approve Radical Palette Shift from Tech Black to Holographic Gradients",
     "APPLIES_SKILL", "Color Theory"),
    ("Apex Wearables Rebranding", "DOCUMENTED_IN", "Apex Rebrand Brief"),
    ("Kai Tanaka", "HAS_SKILL", "Copywriting"),
    ("Kai Tanaka", "WORKED_ON", "Apex Wearables Rebranding"),
    ("Marcus Vance", "LEADS", "Apex Wearables Rebranding"),
    ("Priya Nair", "HAS_SKILL", "Color Theory"),
    ("Priya Nair", "WORKED_ON", "Apex Wearables Rebranding"),

    # --- Verdant: sustainable set materials --------------------------------
    ("Verdant Skincare Sustainability Series", "HAS_DECISION",
     "Adopt Recyclable Set Materials for the Verdant Series"),
    ("Adopt Recyclable Set Materials for the Verdant Series", "PROPOSED_BY",
     "Priya Nair"),
    ("Adopt Recyclable Set Materials for the Verdant Series", "APPROVED_BY",
     "Sarah Jenkins"),
    ("Verdant Skincare Sustainability Series", "DOCUMENTED_IN",
     "Verdant Sustainability Report"),
    ("Priya Nair", "WORKED_ON", "Verdant Skincare Sustainability Series"),
    ("Tom Becker", "WORKED_ON", "Verdant Skincare Sustainability Series"),
    ("Tom Becker", "HAS_SKILL", "Cinematography"),
    ("Tom Becker", "USES_TOOL", "DaVinci Resolve"),
    ("Nina Volkova", "LEADS", "Verdant Skincare Sustainability Series"),

    # --- Pulse Athletics: practical pyrotechnics ---------------------------
    ("Pulse Athletics Super Bowl Spot", "HAS_DECISION",
     "Use Practical Pyrotechnics over CGI for the Pulse Athletics Spot"),
    ("Use Practical Pyrotechnics over CGI for the Pulse Athletics Spot",
     "PROPOSED_BY", "Tom Becker"),
    ("Use Practical Pyrotechnics over CGI for the Pulse Athletics Spot",
     "APPROVED_BY", "Sarah Jenkins"),
    ("Use Practical Pyrotechnics over CGI for the Pulse Athletics Spot",
     "INVOLVES_TOOL", "DaVinci Resolve"),
    ("Pulse Athletics Super Bowl Spot", "DOCUMENTED_IN",
     "Pulse Athletics Shoot Plan"),
    ("Tom Becker", "WORKED_ON", "Pulse Athletics Super Bowl Spot"),
    ("Liam O'Brien", "WORKED_ON", "Pulse Athletics Super Bowl Spot"),
    ("Liam O'Brien", "HAS_SKILL", "Motion Graphics"),
    ("Liam O'Brien", "USES_TOOL", "Adobe After Effects"),
    ("Liam O'Brien", "USES_TOOL", "Cinema 4D"),
    ("Nina Volkova", "LEADS", "Pulse Athletics Super Bowl Spot"),

    # --- Aurora Bank: voice repositioning ----------------------------------
    ("Aurora Bank Trust Rebuild", "HAS_DECISION",
     "Reposition Aurora Bank Voice from Corporate to Human"),
    ("Reposition Aurora Bank Voice from Corporate to Human", "PROPOSED_BY",
     "Mei Lin"),
    ("Reposition Aurora Bank Voice from Corporate to Human", "APPROVED_BY",
     "Marcus Vance"),
    ("Reposition Aurora Bank Voice from Corporate to Human", "APPLIES_SKILL",
     "Copywriting"),
    ("Aurora Bank Trust Rebuild", "DOCUMENTED_IN", "Aurora Bank Brand Audit"),
    ("Mei Lin", "HAS_SKILL", "Copywriting"),
    ("Mei Lin", "WORKED_ON", "Aurora Bank Trust Rebuild"),
    ("Hannah Schmidt", "WORKED_ON", "Aurora Bank Trust Rebuild"),
    ("Hannah Schmidt", "HAS_SKILL", "UX Prototyping"),
    ("Hannah Schmidt", "USES_TOOL", "Figma"),
    ("Raj Patel", "WORKED_ON", "Aurora Bank Trust Rebuild"),
    ("Raj Patel", "HAS_SKILL", "Data Storytelling"),

    # --- Cosmo: original orchestral score ----------------------------------
    ("Cosmo Streaming Launch Trailer", "HAS_DECISION",
     "Score the Cosmo Trailer with an Original Orchestral Theme"),
    ("Score the Cosmo Trailer with an Original Orchestral Theme", "PROPOSED_BY",
     "Aisha Bello"),
    ("Score the Cosmo Trailer with an Original Orchestral Theme", "APPROVED_BY",
     "Marcus Vance"),
    ("Score the Cosmo Trailer with an Original Orchestral Theme", "INVOLVES_TOOL",
     "Pro Tools"),
    ("Score the Cosmo Trailer with an Original Orchestral Theme", "APPLIES_SKILL",
     "Sound Design"),
    ("Cosmo Streaming Launch Trailer", "DOCUMENTED_IN",
     "Cosmo Trailer Sound Brief"),
    ("Aisha Bello", "HAS_SKILL", "Sound Design"),
    ("Aisha Bello", "USES_TOOL", "Pro Tools"),
    ("Aisha Bello", "WORKED_ON", "Cosmo Streaming Launch Trailer"),
    ("Carlos Mendez", "WORKED_ON", "Cosmo Streaming Launch Trailer"),
    ("Carlos Mendez", "HAS_SKILL", "3D Environment Art"),
    ("Carlos Mendez", "HAS_SKILL", "Virtual Production"),
    ("Carlos Mendez", "USES_TOOL", "Blender"),
    ("Carlos Mendez", "USES_TOOL", "Unreal Engine 5"),

    # --- Cross-project links & department charter --------------------------
    ("Carlos Mendez", "WORKED_ON", "Lumina Electric SUV Global Launch"),
    ("Elena Rostova", "MEMBER_OF", "Immersive Team Charter"),
    ("Diego Marquez", "MEMBER_OF", "Immersive Team Charter"),
    ("Carlos Mendez", "MEMBER_OF", "Immersive Team Charter"),
]

# ---------------------------------------------------------------------------
# 8. TOPIC FALLBACKS
#    When the LLM-extracted keyword doesn't fuzzy-match a node id directly,
#    these colloquial phrases map to the correct canonical node id.
# ---------------------------------------------------------------------------
TOPIC_FALLBACKS = {
    "virtual sets": "Utilize Virtual Production Stages over Location Scouting",
    "virtual production": "Utilize Virtual Production Stages over Location Scouting",
    "virtual production stages": "Utilize Virtual Production Stages over Location Scouting",
    "location scouting": "Utilize Virtual Production Stages over Location Scouting",
    "lumina": "Lumina Electric SUV Global Launch",
    "electric suv": "Lumina Electric SUV Global Launch",
    "suv": "Lumina Electric SUV Global Launch",
    "spark ar": "Spark AR Filter Design",
    "ar filter": "Spark AR Filter Design",
    "filter design": "Spark AR Filter Design",
    "neon pulse": "Neon Pulse Music Festival Promo",
    "music festival": "Neon Pulse Music Festival Promo",
    "palette": "Approve Radical Palette Shift from Tech Black to Holographic Gradients",
    "palette shift": "Approve Radical Palette Shift from Tech Black to Holographic Gradients",
    "holographic": "Approve Radical Palette Shift from Tech Black to Holographic Gradients",
    "holographic gradients": "Approve Radical Palette Shift from Tech Black to Holographic Gradients",
    "radical visual": "Approve Radical Palette Shift from Tech Black to Holographic Gradients",
    "apex": "Apex Wearables Rebranding",
    "wearables": "Apex Wearables Rebranding",
    "rebrand": "Apex Wearables Rebranding",
    "copywriter": "Kai Tanaka",
    "unreal": "Unreal Engine 5",
    "unreal engine": "Unreal Engine 5",
    # --- expanded topics ---------------------------------------------------
    "verdant": "Verdant Skincare Sustainability Series",
    "skincare": "Verdant Skincare Sustainability Series",
    "sustainability": "Adopt Recyclable Set Materials for the Verdant Series",
    "recyclable": "Adopt Recyclable Set Materials for the Verdant Series",
    "pulse athletics": "Pulse Athletics Super Bowl Spot",
    "super bowl": "Pulse Athletics Super Bowl Spot",
    "pyrotechnics": "Use Practical Pyrotechnics over CGI for the Pulse Athletics Spot",
    "aurora": "Aurora Bank Trust Rebuild",
    "aurora bank": "Aurora Bank Trust Rebuild",
    "bank voice": "Reposition Aurora Bank Voice from Corporate to Human",
    "cosmo": "Cosmo Streaming Launch Trailer",
    "trailer": "Cosmo Streaming Launch Trailer",
    "orchestral": "Score the Cosmo Trailer with an Original Orchestral Theme",
    "score": "Score the Cosmo Trailer with an Original Orchestral Theme",
}

# Convenience: the lists that contribute graph node properties, keyed by the
# field name app.py uses to tag each node's "kind".
PRIMARY_LISTS = {
    "person": CREATIVE_TALENT,
    "campaign": CAMPAIGNS,
    "skill": SKILLS,
    "tool": CREATIVE_TOOLS,
    "decision": CREATIVE_DECISIONS,
    "document": CREATIVE_DOCUMENTS,
}
