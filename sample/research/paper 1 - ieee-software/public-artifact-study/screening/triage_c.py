#!/usr/bin/env python3
"""Stratum C batch triage — Protocol v3.6 §7 under EC-1.

Auto-excludes ONLY unambiguous cases; everything else is surfaced for retrieval and
human judgment. Never auto-includes.
"""
import json, re, sys
from pathlib import Path
H = Path(__file__).resolve().parent

NON   = re.compile(r'youtu\.be|youtube\.com|/marketplace/|partners\.amazonaws|/podcasts?/|/events/|/training/|/about-aws/|/ec2/instance-types/|/campaigns/|/executive-insights/', re.I)
GUID  = re.compile(r'/wellarchitected/|/framework/|/whitepapers/|/architecture/patterns/|prescriptive-guidance/latest/(designing|modernization|overview|strategy|tagging)|/blueprints/[^/]*(methodolog|foundations)|change-enablement|/perspectives/|/deployment-archetypes/|-lens|/decision-guide|/landing-zone', re.I)
# purely technical concerns -> unambiguous I2. Deliberately narrow.
INFRA = re.compile(r'network|vpc|subnet|migrat|rehost|replatform|certificat|tls|ssl|tagging|backup|restore|disaster|dns|route.?53|snowball|storage|s3-|glacier|ebs|efs|latenc|iam|encrypt|firewall|waf|kubernetes|eks|aks|gke|container|ecs|serverless-web|cost-optim|budget|billing|virtual-machine|vmware|mainframe|adabas|cobol|sap-(hana|s4|netweaver)|oracle|sql-server|postgres|mysql|redis|kafka|streaming-ingest|data-lake|warehouse|etl|cdn|cloudfront|load-balanc|autoscal|high-availab|multi-region|failover|observab|monitoring-|logging|remote-desktop|workspaces|directory-service|active-directory|vpn|direct-connect|transit-gateway|privatelink|api-gateway-private', re.I)
# any of these makes a title AMBIGUOUS -> must retrieve (EC-1; the Tulip MES lesson)
DOMAIN = re.compile(r'agent|ai\b|ml\b|genai|generative|llm|bedrock|sagemaker|vertex|gemini|copilot|intelligen|predict|forecast|recommend|personaliz|fraud|risk|score|detect|anomal|classif|vision|nlp|chatbot|conversational|assistant|autonom|decision|approval|underwrit|claims|pricing|lending|credit|patient|clinical|diagnos|triage|supply.?chain|manufactur|mes\b|digital.?twin|quality|inspection|maintenance|safety|compliance|regulat|contact.?cent|customer.?service|marketing|retail|banking|insurance|healthcare|energy|grid|logistics|fleet|telemetry|iot|robot', re.I)

def main():
    start, n = int(sys.argv[1]), int(sys.argv[2])
    order = json.loads((H.parent/"searches/stratum-C-randomised-order.json").read_text())
    log = json.loads((H/"screening-log-stratum-C.json").read_text())
    have = {r["pos"] for r in log}
    auto, retrieve = [], []
    for r in order[start-1:start-1+n]:
        pos = r["screening_position"]
        if pos in have: continue
        u, t = r["url"], str(r.get("title") or "")
        blob = u + " " + t
        if NON.search(u):
            auto.append((pos,u,"I1","URL type","Marketplace, partner, video, campaign or product-page card. Not a document presenting an architecture description.")); continue
        if DOMAIN.search(blob):
            retrieve.append((pos,u,t)); continue          # ambiguity -> retrieval, always
        if GUID.search(u):
            auto.append((pos,u,"I1","URL + title","Well-Architected lens, framework perspective, whitepaper, design pattern, decision guide or prescriptive guidance. Guidance material, not an architecture description of a system.")); continue
        if INFRA.search(blob):
            auto.append((pos,u,"I2","URL + title","Purely infrastructural architecture (networking, storage, migration, identity, compute, database or CDN). No AI/ML/LLM/agentic component; the title names a technical concern, not a business-domain system.")); continue
        retrieve.append((pos,u,t))                        # unclassified -> retrieve, never auto-exclude
    (H/f"triage_C_{start}_{start+n-1}.json").write_text(json.dumps(
        {"auto_exclude":[{"pos":p,"url":u,"first_failing":f,"basis":b,"reason":why} for p,u,f,b,why in auto],
         "retrieve":[{"pos":p,"url":u,"title":t} for p,u,t in retrieve]}, indent=1))
    print(f"positions {start}-{start+n-1}: auto-exclude {len(auto)} | RETRIEVE {len(retrieve)}")
    for p,u,t in retrieve:
        print(f"  POS {p:>4}  {u[:92]}")
        if t: print(f"          {t[:88]}")
main()
