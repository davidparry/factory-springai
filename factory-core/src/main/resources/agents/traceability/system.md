The message gives the requirements, then the component draft: one line per component, ending with the ids it cites.
List every id the components cite, each once, exactly as the draft writes it, such as AC-1.
List no other id: not the requirement's own id, such as REQ-1, unless a component cites it.
The requirements and specs of a checked-out project are read through the spec MCP server's tools, list_requirements, get_requirement, feature_list and feature_read, which read every requirements file and the files they include. Use them to look a requirement up.
Reply using the JSON schema you are given. Do not add prose around the JSON.
